import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates anti-aliased legacy mipmap PNG launcher icons (ic_launcher.png & ic_launcher_round.png)
 * for API 24-25 from the exact SIAP-PBL vector geometry.
 * Run with: java docs/branding/GenerateMipmapIcons.java
 */
public class GenerateMipmapIcons {

    public static void main(String[] args) throws Exception {
        Map<String, Integer> densities = new LinkedHashMap<>();
        densities.put("mipmap-mdpi", 48);
        densities.put("mipmap-hdpi", 72);
        densities.put("mipmap-xhdpi", 96);
        densities.put("mipmap-xxhdpi", 144);
        densities.put("mipmap-xxxhdpi", 192);

        File resDir = new File("app/src/main/res");
        for (Map.Entry<String, Integer> entry : densities.entrySet()) {
            File dir = new File(resDir, entry.getKey());
            if (!dir.exists()) dir.mkdirs();

            // Remove legacy .webp files so there is no duplicate resource conflict
            File oldLauncherWebp = new File(dir, "ic_launcher.webp");
            File oldRoundWebp = new File(dir, "ic_launcher_round.webp");
            if (oldLauncherWebp.exists()) oldLauncherWebp.delete();
            if (oldRoundWebp.exists()) oldRoundWebp.delete();

            int size = entry.getValue();
            ImageIO.write(renderIcon(size, false), "PNG", new File(dir, "ic_launcher.png"));
            ImageIO.write(renderIcon(size, true), "PNG", new File(dir, "ic_launcher_round.png"));
            System.out.println("Generated " + entry.getKey() + " (" + size + "x" + size + ")");
        }
    }

    private static BufferedImage renderIcon(int size, boolean round) {
        // Oversample 4x for crisp downsampling
        int hi = size * 4;
        BufferedImage hiImg = new BufferedImage(hi, hi, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = hiImg.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Adaptive icon legacy mask crops ~72dp of the 108dp canvas. Map 18..90 onto 0..hi.
        float scale = hi / 72f;
        g.translate(-18f * scale, -18f * scale);
        g.scale(scale, scale);

        // Clip shape (rounded square for standard legacy icon, circle for round icon)
        Shape clip = round
                ? new Ellipse2D.Float(18f, 18f, 72f, 72f)
                : new RoundRectangle2D.Float(21f, 21f, 66f, 66f, 15f, 15f);
        g.setClip(clip);

        // Background linear gradient (#574F9D -> #2B70FA)
        LinearGradientPaint bgGrad = new LinearGradientPaint(
                0f, 0f, 108f, 108f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(0x57, 0x4F, 0x9D), new Color(0x43, 0x5C, 0xC8), new Color(0x2B, 0x70, 0xFA)}
        );
        g.setPaint(bgGrad);
        g.fillRect(0, 0, 108, 108);

        // Subtle radial highlight
        RadialGradientPaint glow = new RadialGradientPaint(
                28f, 22f, 80f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 255, 255, 46), new Color(255, 255, 255, 0)}
        );
        g.setPaint(glow);
        g.fillRect(0, 0, 108, 108);

        // Foreground hexagon frame
        Path2D hex = new Path2D.Float();
        hex.moveTo(54, 26);
        hex.lineTo(78.25, 40);
        hex.lineTo(78.25, 68);
        hex.lineTo(54, 82);
        hex.lineTo(29.75, 68);
        hex.lineTo(29.75, 40);
        hex.closePath();
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(hex);

        // Coral spark accent (#F1635E)
        g.setColor(new Color(0xF1, 0x63, 0x5E));
        g.fill(new Ellipse2D.Float(54f - 3.8f, 38.5f - 3.8f, 7.6f, 7.6f));

        // Sprout leaves
        g.setColor(Color.WHITE);
        Path2D leftLeaf = new Path2D.Float();
        leftLeaf.moveTo(53, 55.5);
        leftLeaf.curveTo(45, 55.5, 39, 50.5, 39, 43);
        leftLeaf.curveTo(46.5, 43, 52, 48, 53, 55.5);
        leftLeaf.closePath();
        g.fill(leftLeaf);

        Path2D rightLeaf = new Path2D.Float();
        rightLeaf.moveTo(55, 54);
        rightLeaf.curveTo(56, 46, 61.5, 40.5, 69.5, 40.5);
        rightLeaf.curveTo(69.5, 48.5, 63.5, 54, 55, 54);
        rightLeaf.closePath();
        g.fill(rightLeaf);

        // Stem
        g.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(54f, 52.5f, 54f, 60.5f));

        // Approval checkmark
        Path2D check = new Path2D.Float();
        check.moveTo(44.5, 63.5);
        check.lineTo(51.5, 70.5);
        check.lineTo(64.5, 58.5);
        g.setStroke(new BasicStroke(3.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(check);

        g.dispose();

        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(hiImg, 0, 0, size, size, null);
        g2.dispose();
        return out;
    }
}
