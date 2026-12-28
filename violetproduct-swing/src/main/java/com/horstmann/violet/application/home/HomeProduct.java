package com.horstmann.violet.application.home;

import java.awt.Shape;
import java.util.List;
import java.util.ResourceBundle;

import javax.swing.Icon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import com.horstmann.violet.application.ai.AiSkill;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.help.GettingStartedScenes;
import com.horstmann.violet.application.menu.FileMenu;
import com.horstmann.violet.application.menu.HelpMenu;
import com.horstmann.violet.application.menu.MenuFactory;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.application.product.ProductFamily;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.PluginRegistry;

/**
 * Violet Home Editor: plans of houses only, with the menus and tools they need. A blank plan is ready at the first start.
 */
@ManagedBean(registeredManually = true)
public class HomeProduct implements IVioletProduct
{
    private final ResourceBundle texts = ResourceBundle.getBundle(HomeProduct.class.getName());

    @Override
    public String getName()
    {
        return ProductFamily.HOME_EDITOR;
    }

    @Override
    public String getHomePage()
    {
        return this.texts.getString("homepage.url");
    }

    @Override
    public String getPreferencesNode()
    {
        return "home";
    }

    @Override
    public boolean isUsingShapeLibraries()
    {
        return false;
    }

    @Override
    public List<JMenu> createMenus(MainFrame mainFrame, MenuFactory menuFactory)
    {
        return List.of(menuFactory.getFileMenu(mainFrame), menuFactory.getEditMenu(mainFrame),
                menuFactory.getDocumentMenu(mainFrame), menuFactory.getHelpMenu(mainFrame));
    }

    /**
     * "New plan" instead of the kinds of diagrams, and no export to the editors of diagrams
     */
    @Override
    public void customizeFileMenu(FileMenu fileMenu)
    {
        JMenuItem newPlanItem = new JMenuItem(this.texts.getString("file.new_plan"), fileMenu.getFileNewMenu().getIcon());
        newPlanItem.setMnemonic(fileMenu.getFileNewMenu().getMnemonic());
        newPlanItem.addActionListener(e -> createNewPlan(fileMenu));
        JPopupMenu popup = fileMenu.getPopupMenu();
        int index = popup.getComponentIndex(fileMenu.getFileNewMenu());
        popup.remove(index);
        popup.insert(newPlanItem, index);
        fileMenu.getFileExportToOtherEditorItems().forEach(fileMenu.getFileExportToDeviceMenu()::remove);
    }

    /**
     * No user guide yet: that of the website is about the diagrams
     */
    @Override
    public void customizeHelpMenu(HelpMenu helpMenu)
    {
        helpMenu.remove(helpMenu.getUserGuideItem());
    }

    @Override
    public Shape getLogo()
    {
        return HomeLogo.create();
    }

    @Override
    public Icon getSplashPicture()
    {
        return new HomePicture(HomePicture.SPLASH);
    }

    @Override
    public Icon getBanner()
    {
        return new HomePicture(HomePicture.BANNER);
    }

    @Override
    public GettingStartedScenes createGettingStartedScenes()
    {
        return new HomeGettingStartedScenes();
    }

    @Override
    public AiSkill getSkill()
    {
        return new AiSkill("violet-home", "violet-home-editor-skill-",
                List.of("scripts/violet.py", "assets/template.violet.html"),
                ResourceBundle.getBundle(HomeProduct.class.getPackageName() + ".HomeSkill"), new HousePlanSketch());
    }

    /**
     * A blank plan: there is nothing to choose
     */
    @Override
    public void onNothingOpened(FileMenu fileMenu)
    {
        createNewPlan(fileMenu);
    }

    private void createNewPlan(FileMenu fileMenu)
    {
        // The only kind of diagram this application offers
        IDiagramPlugin plugin = this.pluginRegistry.getDiagramPlugins().get(0);
        fileMenu.createNewDiagram(plugin);
    }

    @InjectedBean
    private PluginRegistry pluginRegistry;
}
