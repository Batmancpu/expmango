import io.github.batmancpu.mangoglass.Region;
import io.github.batmancpu.mangoglass.video.VideoMatrix;
import io.github.batmancpu.mangoglass.video.VideoPoint;

public class CompatibilityProbe {
    public static void main(String[] args) {
        Region r=new Region(0f,0f,200f,100f);
        VideoPoint p=VideoMatrix.Companion.windowToUv(r).map(new VideoPoint(100f,50f));
        if (p==null || Math.abs(p.getX()-.5f)>.0001f || Math.abs(p.getY()-.5f)>.0001f)
            throw new AssertionError("Binary mapping changed");
    }
}
