import com.soarclient.skia.gl.Canvas;
import com.soarclient.skia.gl.Canvas.*;
import com.soarclient.gui.settings.SettingsText;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import org.lwjgl.opengl.GL;

public class RenderCheck {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    static void checkSettingsBaseline(Canvas c, int target, Font font) {
        Paint white=new Paint();
        Paint blue=new Paint(); blue.setColor(0xff426ce6);
        c.begin(target,320,120);
        c.drawRect(Rect.makeWH(320,120),white);
        c.drawRRect(RRect.makeXYWH(10,10,140,36,7),blue);
        // The same helper used by MinecraftSettingsScreen, with descenders.
        SettingsText.baseline(c,"Settings",22,35,font,0xff000000);
        c.end();
        glBindTexture(GL_TEXTURE_2D,target);
        int[] pixels=new int[320*120];
        glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
        int ink=0;
        for(int y=0;y<120;y++) for(int x=15;x<145;x++) {
            int p=pixels[(119-y)*320+x];
            if((p&255)<40 && ((p>>>8)&255)<40 && ((p>>>16)&255)<40) {
                check(y>=10 && y<46,"settings label must stay inside its clickable button, y="+y);
                ink++;
            }
        }
        check(ink>20,"settings baseline text rendered");
        check(glGetError()==GL_NO_ERROR,"settings baseline GL error");
        System.out.println("Settings baseline text stays within button bounds");
    }
    static void checkTargetIsolation(Canvas c, int target, int originalFbo) {
        int other = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, other);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,320,120,0,GL_RGBA,GL_UNSIGNED_BYTE,new int[320*120]);
        int otherFbo = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, otherFbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,other,0);
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"sentinel framebuffer");
        // Indexed MRT state differs deliberately, as it can in Minecraft 26.3.
        glColorMaski(0,false,true,false,true);
        glColorMaski(1,true,false,true,false);
        glDisablei(GL_BLEND,0);
        glEnablei(GL_BLEND,1);
        Paint red = new Paint();
        red.setColor(0xffff0000);
        // Reuse the same Canvas across target changes and texture reallocations.
        for (int pass=0;pass<3;pass++) {
            int destination=pass==1?other:target;
            int width=pass==2?160:320;
            if(pass==2) {
                glBindTexture(GL_TEXTURE_2D,target);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,120,0,GL_RGBA,GL_UNSIGNED_BYTE,new int[width*120]);
            }
            c.begin(destination,width,120);
            c.drawRect(Rect.makeXYWH(30,30,30,30),red);
            c.end();
            check(glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)==otherFbo
                    && glGetInteger(GL_READ_FRAMEBUFFER_BINDING)==otherFbo,"independent framebuffer restore");
            check(!glIsEnabledi(GL_BLEND,0) && glIsEnabledi(GL_BLEND,1),"indexed blend restore");
            var mask=org.lwjgl.BufferUtils.createByteBuffer(4);
            glGetBooleani_v(GL_COLOR_WRITEMASK,0,mask);
            check(mask.get(0)==0 && mask.get(1)!=0 && mask.get(2)==0 && mask.get(3)!=0,"slot 0 color mask restore");
            glGetBooleani_v(GL_COLOR_WRITEMASK,1,mask);
            check(mask.get(0)!=0 && mask.get(1)==0 && mask.get(2)!=0 && mask.get(3)==0,"slot 1 color mask untouched");
            glBindTexture(GL_TEXTURE_2D,destination);
            int[] pixels=new int[width*120];
            glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            check(pixels[75*width+45]==0xff0000ff,"explicit render target, pass "+pass);
            if(pass==0) {
                glBindTexture(GL_TEXTURE_2D,other);
                glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
                check(pixels[75*width+45]==0,"unrelated framebuffer must stay untouched");
            }
        }
        glBindFramebuffer(GL_FRAMEBUFFER,originalFbo);
        glColorMaski(0,true,true,true,true);
        glColorMaski(1,true,true,true,true);
        glDisablei(GL_BLEND,1);
        glBindTexture(GL_TEXTURE_2D,target);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,320,120,0,GL_RGBA,GL_UNSIGNED_BYTE,new int[320*120]);
        glDeleteFramebuffers(otherFbo);
        glDeleteTextures(other);
        check(glGetError()==GL_NO_ERROR,"target isolation GL error");
        System.out.println("Explicit target, target switching, resize and indexed MRT state checks passed");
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
        checkTargetIsolation(c,target,fbo);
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
        checkSettingsBaseline(c,target,font);
        c.close();glDeleteFramebuffers(fbo);glDeleteTextures(target);glfwDestroyWindow(window);glfwTerminate();
    }
}
