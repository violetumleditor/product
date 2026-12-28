package com.horstmann.violet.teavm.swing;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * What the browser runs later
 */
public final class BrowserTasks
{
    private BrowserTasks()
    {
    }

    @JSFunctor
    public interface Task extends JSObject
    {
        void run();
    }

    /** Runs an action once the current one is over, sooner than a timer of the browser would */
    @JSBody(params = { "task" }, script = "var post = globalThis.$swingTasks;"
            + "if (!post) { var channel = new MessageChannel(); var queue = []; channel.port1.onmessage = function() { var next = queue.shift(); if (next) { next(); } };"
            + " post = globalThis.$swingTasks = function(next) { queue.push(next); channel.port2.postMessage(0); }; }"
            + "post(task);")
    public static native void postTask(Task task);

    @JSBody(params = { "task", "delay" }, script = "return setTimeout(task, delay);")
    public static native int schedule(Task task, int delay);

    @JSBody(params = { "id" }, script = "clearTimeout(id);")
    public static native void cancel(int id);
}
