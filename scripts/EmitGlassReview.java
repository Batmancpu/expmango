import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

class EmitGlassReview {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) throw new IllegalArgumentException("output and frames required");
        int count = args.length - 1, cols = Math.min(4, count), w = 120, h = 240;
        BufferedImage sheet = new BufferedImage(cols * (w + 2), ((count + cols - 1) / cols) * (h + 2), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        try {
            g.setColor(Color.DARK_GRAY);
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (int i = 0; i < count; i++) {
                BufferedImage frame = ImageIO.read(new File(args[i + 1]));
                if (frame == null) throw new IllegalArgumentException("Invalid frame " + i);
                int height = Math.min(h, Math.round(w * frame.getHeight() / (float) frame.getWidth()));
                g.drawImage(frame, (i % cols) * (w + 2), (i / cols) * (h + 2), w, height, null);
            }
        } finally { g.dispose(); }
        if (!ImageIO.write(sheet, "jpg", new File(args[0]))) throw new IllegalStateException("JPEG writer unavailable");
    }
}
