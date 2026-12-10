package com.horstmann.violet.framework.shape;

/**
 * A fixed label of a shape, part of its drawing ("VCC")
 *
 * @param text as written in the library
 * @param localizedText in the language of the user interface
 */
public record ShapeLabel(String text, String localizedText)
{
}
