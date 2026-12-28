package com.horstmann.violet.framework.file.export;

import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * A graph made of several drawings, of which it shows one at a time: the user chooses the one to print or export
 * ({@link ExportedGraphChooser})
 */
public interface IExportChoice
{
    /**
     * @return what can be printed or exported, the drawing shown first
     */
    List<ExportedView> getExportedViews();

    /**
     * @param name what the user reads
     * @param graph what is then printed or exported
     */
    record ExportedView(String name, IGraph graph)
    {
    }
}
