package com.arcaneguilds.magic.client;

/**
 * Step 2.5: world callouts (move names, damage numbers, "Clash won!") must not sit under the side
 * HUD box. Pure maths so it can be unit tested: labels live in view space (x right and y up, both
 * divided by depth), the HUD rect in normalised device coordinates. A label that overlaps the rect
 * moves right until its left edge clears it.
 */
final class HudDodge {
    /** Gap kept between a moved label and the HUD box, in NDC units (about 4 GUI pixels at 427 wide). */
    static final double MARGIN = 0.02;

    private HudDodge() {}

    /**
     * @param cx      label centre x, view units (right positive)
     * @param halfW   half the label width, view units
     * @param top     label top, view units (up positive)
     * @param height  label height, view units
     * @param m00     projection matrix m00 (NDC x per view x)
     * @param m11     projection matrix m11 (NDC y per view y)
     * @param rx0     HUD rect left, NDC
     * @param ry0     HUD rect bottom, NDC (y up)
     * @param rx1     HUD rect right, NDC
     * @param ry1     HUD rect top, NDC
     * @return how far to move the label right, in view units; 0 when it doesn't overlap
     */
    static double shift(double cx, double halfW, double top, double height,
            double m00, double m11, double rx0, double ry0, double rx1, double ry1) {
        if (!(m00 > 0) || !(m11 > 0) || rx1 <= rx0 || ry1 <= ry0) return 0;
        double lx0 = m00 * (cx - halfW), lx1 = m00 * (cx + halfW);
        double ly1 = m11 * top, ly0 = m11 * (top - height);
        boolean overlap = lx1 > rx0 - MARGIN && lx0 < rx1 + MARGIN && ly1 > ry0 && ly0 < ry1;
        if (!overlap) return 0;
        return (rx1 + MARGIN - lx0) / m00;
    }

    /** GUI-pixel rect (y down) to NDC {x0, y0, x1, y1} with y up. */
    static double[] guiToNdc(int x0, int y0, int x1, int y1, int guiW, int guiH) {
        double w = Math.max(1, guiW), h = Math.max(1, guiH);
        return new double[] {x0 * 2 / w - 1, 1 - y1 * 2 / h, x1 * 2 / w - 1, 1 - y0 * 2 / h};
    }
}
