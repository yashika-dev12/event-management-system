package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Centralised visual theme and reusable rounded Swing components.
 */
public final class Theme {

    public static final Color PRIMARY_DARK_PURPLE = new Color(0x28, 0x26, 0x4C);
    public static final Color MAIN_BACKGROUND = new Color(0xE8, 0xEA, 0xE7);
    public static final Color CRIMSON_ACCENT = new Color(0xA4, 0x00, 0x33);
    public static final Color LAVENDER = new Color(0x95, 0x9E, 0xC9);
    public static final Color MUTED_PURPLE = new Color(0x4E, 0x51, 0x74);

    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT_DARK = new Color(0x1E, 0x1D, 0x38);
    public static final Color TEXT_MUTED = new Color(0x5C, 0x5E, 0x7A);
    public static final Color BORDER_LIGHT = new Color(0xD2, 0xD5, 0xD0);
    public static final Color ROW_ALT = new Color(0xF6, 0xF7, 0xF5);

    private static final String FONT_FAMILY = resolveFontFamily();

    private Theme() {
    }

    private static String resolveFontFamily() {
        String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String f : families) {
            if ("Inter".equalsIgnoreCase(f)) {
                return f;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static Font regular(int size) {
        return font(Font.PLAIN, size);
    }

    public static Font bold(int size) {
        return font(Font.BOLD, size);
    }

    public static void styleTable(JTable table) {
        table.setFont(regular(13));
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_LIGHT);
        table.setSelectionBackground(new Color(0xE3, 0xE6, 0xF3));
        table.setSelectionForeground(TEXT_DARK);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(bold(13));
        header.setBackground(PRIMARY_DARK_PURPLE);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                    c.setForeground(TEXT_DARK);
                }
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final boolean shadow;

        public RoundedPanel(int radius, Color bgColor, boolean shadow) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.shadow = shadow;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int offset = shadow ? 3 : 0;

            if (shadow) {
                g2.setColor(new Color(0, 0, 0, 18));
                g2.fill(new RoundRectangle2D.Double(2, 3, w - 4, h - 4, radius, radius));
            }
            g2.setColor(bgColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, w - offset, h - offset, radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class RoundedButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private final int radius = 12;

        public RoundedButton(String text, Color baseColor, Color hoverColor) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            setFont(bold(13));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 18, 9, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = !isEnabled() ? BORDER_LIGHT
                    : getModel().isRollover() ? hoverColor : baseColor;
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static RoundedButton primaryButton(String text) {
        return new RoundedButton(text, PRIMARY_DARK_PURPLE, MUTED_PURPLE);
    }

    public static RoundedButton accentButton(String text) {
        return new RoundedButton(text, CRIMSON_ACCENT, new Color(0xC2, 0x10, 0x45));
    }

    public static RoundedButton secondaryButton(String text) {
        return new RoundedButton(text, MUTED_PURPLE, PRIMARY_DARK_PURPLE);
    }

    public static class RoundedTextField extends JTextField {
        private final int radius = 10;

        public RoundedTextField(int columns) {
            super(columns);
            setFont(regular(14));
            setForeground(TEXT_DARK);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.setColor(isFocusOwner() ? PRIMARY_DARK_PURPLE : BORDER_LIGHT);
            g2.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class RoundedPasswordField extends JPasswordField {
        private final int radius = 10;

        public RoundedPasswordField(int columns) {
            super(columns);
            setFont(regular(14));
            setForeground(TEXT_DARK);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.setColor(isFocusOwner() ? PRIMARY_DARK_PURPLE : BORDER_LIGHT);
            g2.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
