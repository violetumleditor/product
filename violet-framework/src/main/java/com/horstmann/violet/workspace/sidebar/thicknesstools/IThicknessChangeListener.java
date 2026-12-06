package com.horstmann.violet.workspace.sidebar.thicknesstools;

public interface IThicknessChangeListener
{

    public void onThicknessChange(int newThickness);

    /**
     * Called once the thickness is settled: at the release of the slider after a drag, right after the change otherwise
     */
    public default void onThicknessChangeEnd()
    {
    }

}
