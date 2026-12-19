package org.yuanheng.cookcc;

/**
 * This class is for extended grammar with ( ), +, *, ?, | operators.
 *
 * @author  Heng Yuan
 * @since   0.4
 */
public abstract class AST
{
    /**
     * This symbol value is the parser symbol being
     */
    private final int m_symbol;

    /**
     * This is the string name for the symbol.
     */
    private final String m_symbolName;

    /**
     * The line, column and offset of the start and of the end, or null if the
     * position was not set.
     */
    private int[] m_position;

    /**
     * The name of the input that the node is from.
     */
    private String m_inputName;

    /**
     * Set the integer value of the symbol.
     *
     * @param   symbol
     *          the integer representation of a symbol in the AST.
     * @param   symbolName
     *          the symbol name of the AST.  The parser being generated will attempt to re-use the
     *          same string as much as possible to reduce the memory usage.
     */
    public AST (int symbol, String symbolName)
    {
        m_symbol = symbol;
        m_symbolName = symbolName;
    }

    /**
     * Get the integer value of symbol.
     *
     * @return  the symbol of the node.
     */
    public int getSymbol ()
    {
        return m_symbol;
    }

    /**
     * Get the string representation of the symbol.
     *
     * @return  the string representation of the symbol.
     */
    public String getSymbolName ()
    {
        return m_symbolName;
    }

    /**
     * Set where the text of this node is in the input.  The parser calls this
     * function if it is generated with the position option.
     *
     * @param   inputName
     *          the name of the input, or null.
     * @param   line
     *          the line of the first character, starting from 1.
     * @param   column
     *          the column of the first character, starting from 1.
     * @param   offset
     *          the offset of the first character.
     * @param   endLine
     *          the line right after the last character.
     * @param   endColumn
     *          the column right after the last character.
     * @param   endOffset
     *          the offset right after the last character.
     * @since   1.0.0
     */
    public void setPosition (String inputName, int line, int column, int offset,
                             int endLine, int endColumn, int endOffset)
    {
        m_inputName = inputName;
        m_position = new int[] { line, column, offset, endLine, endColumn, endOffset };
    }

    /**
     * Get the name of the input that this node is from.
     *
     * @return  the name of the input, or null if it has none or the position
     *          was not set.
     * @since   1.0.0
     */
    public String getInputName ()
    {
        return m_inputName;
    }

    /**
     * Get the line of the first character.
     *
     * @return  the line of the first character, or 0 if the position was not set.
     * @since   1.0.0
     */
    public int getLine ()
    {
        return m_position == null ? 0 : m_position[0];
    }

    /**
     * Get the column of the first character.
     *
     * @return  the column of the first character, or 0 if the position was not set.
     * @since   1.0.0
     */
    public int getColumn ()
    {
        return m_position == null ? 0 : m_position[1];
    }

    /**
     * Get the offset of the first character.
     *
     * @return  the offset of the first character, or 0 if the position was not set.
     * @since   1.0.0
     */
    public int getOffset ()
    {
        return m_position == null ? 0 : m_position[2];
    }

    /**
     * Get the line right after the last character.
     *
     * @return  the line right after the last character, or 0 if the position was not set.
     * @since   1.0.0
     */
    public int getEndLine ()
    {
        return m_position == null ? 0 : m_position[3];
    }

    /**
     * Get the column right after the last character.
     *
     * @return  the column right after the last character, or 0 if the position was not set.
     * @since   1.0.0
     */
    public int getEndColumn ()
    {
        return m_position == null ? 0 : m_position[4];
    }

    /**
     * Get the offset right after the last character.
     *
     * @return  the offset right after the last character, or 0 if the position was not set.
     * @since   1.0.0
     */
    public int getEndOffset ()
    {
        return m_position == null ? 0 : m_position[5];
    }

    @Override
    public String toString ()
    {
        return m_symbolName;
    }
}
