package Frontend.battle;

import java.awt.*;

/** Centers short answers as a group and gives wrapped answers their own full-width row. */
final class ChoiceLayout implements LayoutManager {
    private static final int COLUMN_GAP = 16, ROW_GAP = 3;
    private Dimension viewport = new Dimension();
    private Rectangle[] cells = {};
    private int height;

    void fit(Container parent, Dimension space) {
        int count = parent.getComponentCount();
        if (count == 0 || space.width <= 0 || space.height <= 0) return;
        if (viewport.equals(space) && cells.length == count) return;
        viewport = new Dimension(space);
        cells = new Rectangle[count];
        ChoiceButton[] choices = new ChoiceButton[count];
        int widest = 0;
        for (int i = 0; i < count; i++) {
            choices[i] = (ChoiceButton) parent.getComponent(i);
            widest = Math.max(widest, choices[i].singleLineWidth());
        }

        int halfWidth = (space.width - COLUMN_GAP) / 2;
        boolean compact = widest <= halfWidth;
        int columns = 2;
        if (compact) {
            int rowHeight = choices[0].heightAtWidth(widest);
            int rowsThatFit = Math.max(1, (space.height + ROW_GAP) / (rowHeight + ROW_GAP));
            int columnsThatFit = (space.width + COLUMN_GAP) / (widest + COLUMN_GAP);
            columns = Math.min(columnsThatFit, Math.max(2, (count + rowsThatFit - 1) / rowsThatFit));
        }

        int y = 0;
        for (int first = 0; first < count; ) {
            int inRow, cellWidth;
            if (compact) {
                inRow = Math.min(columns, count - first);
                cellWidth = widest;
            } else {
                boolean pair = first + 1 < count && choices[first].singleLineWidth() <= halfWidth
                        && choices[first + 1].singleLineWidth() <= halfWidth;
                inRow = pair ? 2 : 1;
                cellWidth = pair ? halfWidth : space.width;
            }
            int x = (space.width - (inRow * cellWidth + (inRow - 1) * COLUMN_GAP)) / 2;
            int rowHeight = 0;
            for (int i = first; i < first + inRow; i++) {
                int h = choices[i].heightAtWidth(cellWidth);
                cells[i] = new Rectangle(x, y, cellWidth, h);
                rowHeight = Math.max(rowHeight, h);
                x += cellWidth + COLUMN_GAP;
            }
            y += rowHeight + ROW_GAP;
            first += inRow;
        }
        height = y - ROW_GAP;
        parent.invalidate();
        parent.revalidate();
    }

    @Override public void layoutContainer(Container parent) {
        for (int i = 0; i < Math.min(cells.length, parent.getComponentCount()); i++) {
            parent.getComponent(i).setBounds(cells[i]);
        }
    }

    @Override public Dimension preferredLayoutSize(Container parent) { return new Dimension(1, height); }
    @Override public Dimension minimumLayoutSize(Container parent) { return preferredLayoutSize(parent); }
    @Override public void addLayoutComponent(String name, Component child) {}
    @Override public void removeLayoutComponent(Component child) {}
}
