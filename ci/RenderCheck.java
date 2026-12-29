import com.soarclient.skia.gl.Canvas;
import com.soarclient.skia.gl.Canvas.*;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import org.lwjgl.opengl.GL;

public class RenderCheck {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        check(glfwInit(), "GLFW");
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        long window = glfwCreateWindow(320, 120, "SoarLite", 0, 0);
        check(window != 0, "OpenGL 3.3 context");
        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        System.out.println(glGetString(GL_RENDERER));
        int target = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, target);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,320,120,0,GL_RGBA,GL_UNSIGNED_BYTE,new int[320*120]);
        int fbo = glGenFramebuffers();
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, target, 0);
        Canvas c = new Canvas();
        Path assets = Path.of("src/main/resources/assets/soar");
        Font font = new Font(new Typeface(Files.readAllBytes(assets.resolve("fonts/Inter-Regular-CJKsc.ttf"))),20);
        Image logo = Image.makeFromEncoded(Files.readAllBytes(assets.resolve("logo.png")));
        Paint p = new Paint();
        c.begin(target,320,120);
        c.drawRRect(RRect.makeXYWH(10,10,300,100,20),p);
        c.save();
        c.translate(20,20);
        c.clipRRect(RRect.makeXYWH(0,0,80,80,12),ClipMode.INTERSECT,true);
        p.setColor(0xff000000);
        c.drawImageRect(logo,Rect.makeWH(logo.getWidth(),logo.getHeight()),Rect.makeWH(80,80),p);
        c.restore();
        p.setColor(0xff000000);
        c.drawString("SoarLite",120,68,font,p);
        c.end();
        check(glGetInteger(GL_TEXTURE_BINDING_2D)==target && glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)==fbo,"state restore");
        int[] pixels=new int[320*120];
        glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
        check(glGetError()==GL_NO_ERROR,"GL error");
        check(pixels[109*320+10]==0 && pixels[60*320+290]==-1,"rounded white panel");
        int ink=0,logoPixels=0;
        for(int y=20;y<100;y++) for(int x=20;x<290;x++) {
            int pixel=pixels[y*320+x];
            if(x<100 && pixel!=-1)logoPixels++;
            if(x>=120 && (pixel&255)<100)ink++;
        }
        check(ink>50 && logoPixels>50,"black text and image: ink="+ink+", logo="+logoPixels);
        System.out.println("OpenGL checks passed: "+ink+" dark text pixels, "+logoPixels+" image pixels");
        c.close();glDeleteFramebuffers(fbo);glDeleteTextures(target);glfwDestroyWindow(window);glfwTerminate();
    }
}
