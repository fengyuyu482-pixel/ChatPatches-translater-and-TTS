package obro1961.chatpatches.gui;

/** Vanilla divides the wrap width by chat scale before drawing with that scale.
 * Both getWidth() and the widget position are already in scaled GUI units. */
public final class GearLayout {
    public static final int SIZE = 20;
    private GearLayout() {}

    public static int x(int width, int chatWidth, int offset, boolean search, boolean expanded, boolean menu) {
        int reservedLeft = 0;
        if (search) {
            reservedLeft = expanded ? Math.max(22 + width / 4, (int) (width * .31)) : 18;
            if (menu) reservedLeft = Math.max(reservedLeft, 148);
        }
        int right = Math.max(0, width - SIZE - 2);
        int left = Math.min(right, Math.max(2, reservedLeft + 2));
        return Math.clamp((long) chatWidth + 4 + offset, left, right);
    }

    public static int y(int height, int offset) {
        int bottom = Math.max(0, height - SIZE - 16);
        return Math.clamp((long) height - 37 - offset, Math.min(2, bottom), bottom);
    }
}
