package com.horstmann.violet.teavm.swing;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Takes away of the classes what has no use in a page, so that TeaVM has less to compile and needs fewer classes:
 * <ul>
 * <li>the locks: threads run in turn, and a method taking a lock is one that may wait, much slower; but those of the methods
 * waiting on them;</li>
 * <li>what is done when there is a security manager;</li>
 * <li>the rights of the code;</li>
 * <li>the assertions;</li>
 * <li>the groups of threads.</li>
 * </ul>
 */
final class ClassSimplifier extends ClassVisitor
{
    ClassSimplifier(ClassVisitor next)
    {
        super(Opcodes.ASM9, next);
    }

    @Override
    public void visit(int version, int access, String name, String signature, String superName, String[] interfaces)
    {
        this.className = name;
        super.visit(version, access, name, signature, superName, interfaces);
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
    {
        ClassVisitor next = this.cv;
        String owner = this.className;
        return new MethodNode(Opcodes.ASM9, access, name, descriptor, signature, exceptions)
        {
            @Override
            public void visitEnd()
            {
                if (this.name.equals("getAccessControlContext") && this.instructions.size() > 0)
                {
                    returnNothing(this);
                }
                removeLocks(this);
                if (removeUselessBranches(this))
                {
                    removeDeadCode(owner, this);
                }
                accept(next);
            }
        };
    }

    private static void returnNothing(MethodNode method)
    {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables.clear();
        method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
    }

    private static void removeLocks(MethodNode method)
    {
        for (AbstractInsnNode instruction : method.instructions)
        {
            if (instruction instanceof MethodInsnNode call && (call.name.equals("wait") || call.name.startsWith("notify"))
                    && (call.desc.equals("()V") || call.desc.equals("(J)V")))
            {
                return;
            }
        }
        method.access &= ~Opcodes.ACC_SYNCHRONIZED;
        for (AbstractInsnNode instruction : method.instructions.toArray())
        {
            if (instruction.getOpcode() == Opcodes.MONITORENTER || instruction.getOpcode() == Opcodes.MONITOREXIT)
            {
                method.instructions.set(instruction, new InsnNode(Opcodes.POP));
            }
        }
    }

    /** @return true if something can't be reached any more */
    private static boolean removeUselessBranches(MethodNode method)
    {
        boolean result = false;
        for (AbstractInsnNode instruction : method.instructions.toArray())
        {
            if (instruction instanceof FieldInsnNode field && field.name.equals("$assertionsDisabled")
                    && field.getOpcode() == Opcodes.GETSTATIC && field.getNext().getOpcode() == Opcodes.IFNE)
            {
                JumpInsnNode test = (JumpInsnNode) field.getNext();
                method.instructions.set(test, new JumpInsnNode(Opcodes.GOTO, test.label));
                method.instructions.remove(field);
                result = true;
                continue;
            }
            if (!(instruction instanceof MethodInsnNode call))
            {
                continue;
            }
            if (call.owner.equals("java/lang/System") && call.name.equals("getSecurityManager"))
            {
                result |= removeSecurityBranches(method, call);
            }
            else if (call.owner.equals("java/lang/Thread") && call.name.equals("holdsLock"))
            {
                method.instructions.insertBefore(call, new InsnNode(Opcodes.POP));
                method.instructions.set(call, new InsnNode(Opcodes.ICONST_1));
            }
            else if (call.owner.equals("sun/util/logging/PlatformLogger") && call.name.equals("isLoggable"))
            {
                // Neither the logger nor the level
                method.instructions.insertBefore(call, new InsnNode(Opcodes.POP2));
                AbstractInsnNode next = call.getNext();
                // With a label between them, the test is also the one of another value
                if (next.getOpcode() == Opcodes.IFEQ)
                {
                    method.instructions.set(next, new JumpInsnNode(Opcodes.GOTO, ((JumpInsnNode) next).label));
                    method.instructions.remove(call);
                }
                else
                {
                    method.instructions.set(call, new InsnNode(Opcodes.ICONST_0));
                }
                result = true;
            }
            else if (call.name.equals("<init>") && call.desc.startsWith("(Ljava/lang/ThreadGroup;")
                    && call.owner.equals("java/lang/Thread"))
            {
                removeGroup(method, call);
            }
        }
        return result;
    }

    private static boolean removeSecurityBranches(MethodNode method, MethodInsnNode call)
    {
        InsnNode nothing = new InsnNode(Opcodes.ACONST_NULL);
        method.instructions.set(call, nothing);
        AbstractInsnNode next = getNext(nothing);
        if (next == nothing.getNext() && next instanceof JumpInsnNode test
                && (test.getOpcode() == Opcodes.IFNULL || test.getOpcode() == Opcodes.IFNONNULL))
        {
            method.instructions.remove(nothing);
            return replaceTest(method, test);
        }
        if (next.getOpcode() != Opcodes.ASTORE)
        {
            return false;
        }
        boolean result = false;
        int variable = ((VarInsnNode) next).var;
        for (AbstractInsnNode instruction = next.getNext(); instruction != null;)
        {
            AbstractInsnNode following = instruction.getNext();
            if (instruction instanceof VarInsnNode use && use.var == variable)
            {
                if (use.getOpcode() != Opcodes.ALOAD)
                {
                    break;
                }
                if (getNext(use) instanceof JumpInsnNode test
                        && (test.getOpcode() == Opcodes.IFNULL || test.getOpcode() == Opcodes.IFNONNULL))
                {
                    following = test.getNext();
                    method.instructions.remove(use);
                    result |= replaceTest(method, test);
                }
            }
            instruction = following;
        }
        return result;
    }

    /** Of a test of what is always null */
    private static boolean replaceTest(MethodNode method, JumpInsnNode test)
    {
        if (test.getOpcode() == Opcodes.IFNULL)
        {
            method.instructions.set(test, new JumpInsnNode(Opcodes.GOTO, test.label));
            return true;
        }
        if (test.getOpcode() == Opcodes.IFNONNULL)
        {
            method.instructions.remove(test);
            return true;
        }
        return false;
    }

    private static AbstractInsnNode getNext(AbstractInsnNode instruction)
    {
        AbstractInsnNode result = instruction.getNext();
        while (result != null && result.getOpcode() < 0)
        {
            result = result.getNext();
        }
        return result;
    }

    /** Has a thread made without its group */
    private static void removeGroup(MethodNode method, MethodInsnNode call)
    {
        String rest = call.desc.substring("(Ljava/lang/ThreadGroup;".length());
        if (rest.contains("Z)"))
        {
            method.instructions.insertBefore(call, new InsnNode(Opcodes.POP));
        }
        if (rest.contains("J"))
        {
            method.instructions.insertBefore(call, new InsnNode(Opcodes.POP2));
        }
        boolean isRunnable = rest.startsWith("Ljava/lang/Runnable;");
        boolean isNamed = rest.contains("Ljava/lang/String;");
        if (isRunnable && isNamed)
        {
            method.instructions.insertBefore(call, new InsnNode(Opcodes.DUP2_X1));
            method.instructions.insertBefore(call, new InsnNode(Opcodes.POP2));
        }
        else
        {
            method.instructions.insertBefore(call, new InsnNode(Opcodes.SWAP));
        }
        method.instructions.insertBefore(call, new InsnNode(Opcodes.POP));
        call.desc = "(" + (isRunnable ? "Ljava/lang/Runnable;" : "") + (isNamed ? "Ljava/lang/String;" : "") + ")V";
    }

    private static void removeDeadCode(String owner, MethodNode method)
    {
        try
        {
            Frame<BasicValue>[] frames = new Analyzer<BasicValue>(new BasicInterpreter()).analyzeAndComputeMaxs(owner, method);
            AbstractInsnNode[] instructions = method.instructions.toArray();
            for (int i = 0; i < instructions.length; i++)
            {
                if (frames[i] == null && instructions[i].getOpcode() >= 0)
                {
                    method.instructions.remove(instructions[i]);
                }
            }
            method.tryCatchBlocks.removeIf(ClassSimplifier::isEmpty);
            // The frames of the former code are of no use to TeaVM
            for (AbstractInsnNode instruction : method.instructions.toArray())
            {
                if (instruction.getType() == AbstractInsnNode.FRAME)
                {
                    method.instructions.remove(instruction);
                }
            }
        }
        catch (AnalyzerException e)
        {
            throw new IllegalStateException(owner + "." + method.name + method.desc, e);
        }
    }

    private static boolean isEmpty(TryCatchBlockNode block)
    {
        for (AbstractInsnNode instruction = block.start; instruction != null && instruction != block.end; instruction = instruction
                .getNext())
        {
            if (instruction.getOpcode() >= 0)
            {
                return false;
            }
        }
        return true;
    }

    private String className;
}
