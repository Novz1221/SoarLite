package com.soarclient.skia.gl;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.joml.Matrix3x2f;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.stb.STBTruetype.*;
import static org.lwjgl.stb.STBImage.*;
import static org.lwjgl.opengl.GL33C.*;

/** OpenGL UI. Geometry is batched until the texture or clipping region changes. */
public final class Canvas {
    public record Rect(float x,float y,float w,float h) {
        public static Rect makeXYWH(float x,float y,float w,float h){return new Rect(x,y,w,h);}
        public static Rect makeWH(float w,float h){return new Rect(0,0,w,h);}
        public float getWidth(){return w;}
        public float getHeight(){return h;}
        public float getLeft(){return x;}
        public float getTop(){return y;}
    }
    public record RRect(Rect rect,float tl,float tr,float br,float bl) {
        public static RRect makeXYWH(float x,float y,float w,float h,float r){return new RRect(new Rect(x,y,w,h),r,r,r,r);}
        public static RRect makeComplexXYWH(float x,float y,float w,float h,float[] r){return new RRect(new Rect(x,y,w,h),r[0],r[2],r[4],r[6]);}
    }
    public record Path(RRect shape) implements AutoCloseable {
        public static Path makeRRect(RRect r){return new Path(r);}
        public static Path makeRect(Rect r){return new Path(new RRect(r,0,0,0,0));}
        public void close(){}
    }
    public enum ClipMode { INTERSECT }
    public record Shader(float x,float y,float u,float v,int[] colors) {
        public static Shader makeLinearGradient(float x,float y,float u,float v,int[] colors){return new Shader(x,y,u,v,colors);}
    }
    public static final class Paint implements AutoCloseable {
        int color=-1;
        float stroke;
        Shader gradient;
        public void setColor(int c){color=c;}
        public void setARGB(int a,int r,int g,int b){color=a<<24|r<<16|g<<8|b;}
        public void setAlpha(int a){color=(color&0xffffff)|(Math.clamp(a,0,255)<<24);}
        public void setStrokeWidth(float width){stroke=width;}
        public void setShader(Shader s){gradient=s;}
        public void close(){}
    }
    private static final Queue<Integer> retired = new ConcurrentLinkedQueue<>();
    public static final class Image implements AutoCloseable {
        private final int w,h;
        private final int[] pixels;
        private int id;
        public Image(int w,int h,int[] abgr){this.w=w;this.h=h;pixels=abgr;}
        public int getWidth(){return w;}
        public int getHeight(){return h;}
        public int getColor(int x,int y){
            int p=pixels[y*w+x];
            return (p&0xff00ff00)|((p&255)<<16)|((p>>>16)&255);
        }
        public static Image makeDeferredFromEncodedBytes(byte[] data){return makeFromEncoded(data);}
        public static Image makeFromEncoded(byte[] data){
            int[] x={0},y={0},channels={0};
            ByteBuffer rgba=stbi_load_from_memory(BufferUtils.createByteBuffer(data.length).put(data).flip(),x,y,channels,4);
            if(rgba==null) throw new IllegalArgumentException(stbi_failure_reason());
            try {
                int[] pixels=new int[x[0]*y[0]];
                rgba.order(java.nio.ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(pixels);
                return new Image(x[0],y[0],pixels);
            } finally {stbi_image_free(rgba);}
        }
        public void close(){if(id!=0) retired.add(id);id=0;}
    }

    public record FontMetrics(float getAscent,float getDescent) {}
    private record Glyph(int index,int advance,int left,int top,int right,int bottom) {}
    public static final class Typeface {
        final ByteBuffer data;
        final STBTTFontinfo info=STBTTFontinfo.create();
        final Map<Integer,Glyph> glyphs=new HashMap<>();
        final int ascent,descent;
        public Typeface(byte[] bytes){
            data=BufferUtils.createByteBuffer(bytes.length).put(bytes).flip();
            if(!stbtt_InitFont(info,data)) throw new IllegalArgumentException("Invalid font");
            int[] a={0},d={0};
            stbtt_GetFontVMetrics(info,a,d,new int[1]);ascent=a[0];descent=d[0];
        }
        Glyph glyph(int cp){
            return glyphs.computeIfAbsent(cp,key->{
                int i=stbtt_FindGlyphIndex(info,key);
                int[] advance={0},l={0},b={0},r={0},t={0};
                stbtt_GetGlyphHMetrics(info,i,advance,new int[1]);
                stbtt_GetGlyphBox(info,i,l,b,r,t);
                return new Glyph(i,advance[0],l[0],-t[0],r[0],-b[0]);
            });
        }
    }
    public static final class Font {
        final Typeface face;
        final float scale;
        public Font(Typeface face,float size){this.face=face;scale=stbtt_ScaleForMappingEmToPixels(face.info,Math.max(0,size));}
        public FontMetrics getMetrics(){return new FontMetrics(-face.ascent*scale,-face.descent*scale);}
        public Rect measureText(String s){
            float cursor=0,left=0,right=0,top=0,bottom=0;
            for(int i=0;i<s.length();){
                int cp=s.codePointAt(i); i+=Character.charCount(cp);
                Glyph g=face.glyph(cp);
                if(g.right>g.left){
                    if(right==0){left=cursor+g.left;top=g.top;bottom=g.bottom;}
                    top=Math.min(top,g.top);bottom=Math.max(bottom,g.bottom);right=cursor+g.right;
                }else right=cursor+g.advance;
                cursor+=g.advance;
            }
            return new Rect(left*scale,top*scale,(right-left)*scale,(bottom-top)*scale);
        }
    }

    private static final String VERT="""
        #version 330 core
        layout(location=0) in vec4 posUV;
        layout(location=1) in vec4 rgba;
        layout(location=2) in vec4 localBox;
        layout(location=3) in vec4 corners;
        layout(location=4) in vec2 style;
        uniform vec2 screen;
        out vec2 pos,uv;
        out vec4 color,box,radii;
        flat out vec2 mode;
        void main(){
            pos=posUV.xy; uv=posUV.zw; color=rgba; box=localBox; radii=corners; mode=style;
            gl_Position=vec4(pos/screen*vec2(2,-2)+vec2(-1,1),0,1);
        }
        """;
    private static final String FRAG="""
        #version 330 core
        in vec2 pos,uv;
        in vec4 color,box,radii;
        flat in vec2 mode;
        uniform sampler2D tex;
        uniform int count;
        uniform vec4 clips[16],rounding[16];
        out vec4 result;
        float distanceToBox(vec2 p,vec2 halfSize,vec4 rs){
            float r=p.y<0. ? (p.x<0. ? rs.x:rs.y) : (p.x<0. ? rs.w:rs.z);
            r=clamp(r,0.,min(halfSize.x,halfSize.y));
            vec2 d=abs(p)-halfSize+r;
            return length(max(d,0.))+min(max(d.x,d.y),0.)-r;
        }
        void main(){
            result=color;
            if(mode.y==1.) result*=texture(tex,uv);
            else if(mode.y==2.) result.a*=texture(tex,uv).r;
            else {
                float d=distanceToBox(box.xy,box.zw,radii);
                float aa=max(fwidth(d),0.001);
                if(mode.x>0.) d=abs(d)-mode.x*.5;
                result.a*=clamp(.5-d/aa,0.,1.);
            }
            for(int i=0;i<count;i++) result.a*=clamp(.5-distanceToBox(pos-clips[i].xy,clips[i].zw,rounding[i]),0.,1.);
        }
        """;
    private static final int STRIDE=18, ATLAS=2048;
    private static final int[] TRIANGLES={0,1,2,0,2,3};
    private static final Paint WHITE=new Paint();
    private final GLState gl=new GLState();
    private final FloatBuffer vertices=BufferUtils.createFloatBuffer(STRIDE*6*1024);
    private final ArrayList<RRect> clips=new ArrayList<>();
    private record State(Matrix3x2f matrix,float alpha,int depth) {}
    private final Deque<State> stack=new ArrayDeque<>();
    private Matrix3x2f matrix=new Matrix3x2f();
    private float alpha=1;
    private int program,vao,vbo,bound,atlas,penX,penY,row,framebuffer;
    private record Key(Typeface face,int glyph,int height) {}
    private record Tile(int x,int y,int w,int h,int dx,int dy) {}
    private final Map<Key,Tile> tiles=new HashMap<>();

    private int shader(int kind,String source){
        int id=glCreateShader(kind);glShaderSource(id,source);glCompileShader(id);
        if(glGetShaderi(id,GL_COMPILE_STATUS)==0) throw new IllegalStateException(glGetShaderInfoLog(id));
        return id;
    }
    private void init(){
        int v=shader(GL_VERTEX_SHADER,VERT),f=shader(GL_FRAGMENT_SHADER,FRAG);
        program=glCreateProgram(); glAttachShader(program,v);glAttachShader(program,f);glLinkProgram(program);
        glDeleteShader(v);glDeleteShader(f);
        if(glGetProgrami(program,GL_LINK_STATUS)==0) throw new IllegalStateException(glGetProgramInfoLog(program));
        vao=glGenVertexArrays();vbo=glGenBuffers();
        glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);
        for(int i=0;i<5;i++){
            glEnableVertexAttribArray(i);
            glVertexAttribPointer(i,i==4?2:4,GL_FLOAT,false,STRIDE*4,16L*i);
        }
        atlas=texture();
        glTexImage2D(GL_TEXTURE_2D,0,GL_R8,ATLAS,ATLAS,0,GL_RED,GL_UNSIGNED_BYTE,0L);
    }
    private int texture(){
        flush(); int id=glGenTextures();bind(id);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        return id;
    }
    public void begin(int target,int width,int height){
        gl.capture();
        try {
            bound=-1;vertices.clear();stack.clear();clips.clear();matrix.identity();alpha=1;
            // RenderPearl does not leave the main target bound between passes.
            // Never draw into whichever GUI/world framebuffer happened to be last.
            if(framebuffer==0) framebuffer=glGenFramebuffers();
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,framebuffer);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,target,0);
            glDrawBuffer(GL_COLOR_ATTACHMENT0);
            if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
                throw new IllegalStateException("SoarLite UI framebuffer is incomplete");
            while(!retired.isEmpty()) glDeleteTextures(retired.remove());
            if(program==0) init();
            glViewport(0,0,width,height);glUseProgram(program);
            glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);
            glUniform2f(glGetUniformLocation(program,"screen"),width,height);
            glUniform1i(glGetUniformLocation(program,"count"),0);
            bind(atlas);
        } catch(RuntimeException|Error e){gl.restore();throw e;}
    }
    private void bind(int id){if(id!=bound){flush();glBindTexture(GL_TEXTURE_2D,id);bound=id;}}
    private void flush(){
        if(vertices.position()==0)return;
        vertices.flip();glBufferData(GL_ARRAY_BUFFER,vertices,GL_STREAM_DRAW);
        glDrawArrays(GL_TRIANGLES,0,vertices.remaining()/STRIDE);vertices.clear();
    }
    public void end(){try{flush();}finally{gl.restore();}}
    public void close(){
        if(framebuffer!=0){glDeleteFramebuffers(framebuffer);framebuffer=0;}
        if(program!=0){
            glDeleteTextures(atlas);glDeleteProgram(program);glDeleteVertexArrays(vao);
            glDeleteBuffers(vbo);program=0;tiles.clear();penX=penY=row=0;
        }
    }
    public void save(){stack.push(new State(new Matrix3x2f(matrix),alpha,clips.size()));}
    public void saveLayer(Rect unused,Paint p){save();alpha*=(p.color>>>24)/255f;}
    public void restore(){
        if(stack.isEmpty())return;
        State s=stack.pop();matrix=s.matrix;alpha=s.alpha;
        if(clips.size()!=s.depth){
            flush();clips.subList(s.depth,clips.size()).clear();glUniform1i(glGetUniformLocation(program,"count"),clips.size());
        }
    }
    public void scale(float x,float y){matrix.scale(x,y);}
    public void translate(float x,float y){matrix.translate(x,y);}
    public void rotate(float degrees){matrix.rotate((float)Math.toRadians(degrees));}
    private float px(float x,float y){return matrix.m00()*x+matrix.m10()*y+matrix.m20();}
    private float py(float x,float y){return matrix.m01()*x+matrix.m11()*y+matrix.m21();}
    private float zoom(){return (float)Math.hypot(matrix.m00(),matrix.m01());}
    public void clipPath(Path p,ClipMode mode,boolean aa){clipRRect(p.shape,mode,aa);}
    public void clipRRect(RRect r,ClipMode mode,boolean aa){
        int i=clips.size();if(i>=16)return;
        flush();clips.add(r);Rect b=r.rect;
        float x=b.x+b.w/2,y=b.y+b.h/2,z=zoom();
        glUniform4f(glGetUniformLocation(program,"clips["+i+"]"),px(x,y),py(x,y),Math.max(0,b.w*z/2),Math.max(0,b.h*z/2));
        glUniform4f(glGetUniformLocation(program,"rounding["+i+"]"),r.tl*z,r.tr*z,r.br*z,r.bl*z);
        glUniform1i(glGetUniformLocation(program,"count"),i+1);
    }
    private void quad(RRect r,Paint p,int mode,float u,float v,float du,float dv){
        Rect b=r.rect;
        if(b.w<=0||b.h<=0||alpha<=0)return;
        if(vertices.remaining()<6*STRIDE)flush();
        float hw=b.w/2,hh=b.h/2,pad=mode==0?p.stroke/2+1/Math.max(.1f,zoom()):0;
        int c=p.color;
        for(int i:TRIANGLES){
            int a=(i==1||i==2)?1:0,d=i>=2?1:0;
            float dx=(2*a-1)*(hw+pad),dy=(2*d-1)*(hh+pad),x=b.x+hw+dx,y=b.y+hh+dy;
            vertices.put(px(x,y)).put(py(x,y)).put(u+a*du).put(v+d*dv);
            if(p.gradient==null){
                vertices.put(((c>>16)&255)/255f).put(((c>>8)&255)/255f).put((c&255)/255f).put((c>>>24)*alpha/255f);
            }else{
                Shader s=p.gradient;float gx=s.u-s.x,gy=s.v-s.y;
                float t=Math.clamp(((x-s.x)*gx+(y-s.y)*gy)/Math.max(.001f,gx*gx+gy*gy),0f,1f)*(s.colors.length-1);
                int l=s.colors[(int)t],h=s.colors[Math.min((int)t+1,s.colors.length-1)];t-=(int)t;
                for(int shift:new int[]{16,8,0,24}) vertices.put((((l>>>shift)&255)*(1-t)+((h>>>shift)&255)*t)*(shift==24?alpha:1)/255f);
            }
            vertices.put(dx).put(dy).put(hw).put(hh).put(r.tl).put(r.tr).put(r.br).put(r.bl).put(p.stroke).put(mode);
        }
    }
    public void drawRRect(RRect r,Paint p){quad(r,p,0,0,0,0,0);}
    public void drawRect(Rect r,Paint p){
        if(p.gradient!=null && p.gradient.colors.length>2){
            float step=r.w/(p.gradient.colors.length-1);
            for(int i=0;i<p.gradient.colors.length-1;i++) drawRRect(RRect.makeXYWH(r.x+i*step,r.y,step,r.h,0),p);
        }else drawRRect(new RRect(r,0,0,0,0),p);
    }
    public void drawPath(Path path,Paint p){drawRRect(path.shape,p);}
    public void drawCircle(float x,float y,float radius,Paint p){drawRRect(RRect.makeXYWH(x-radius,y-radius,2*radius,2*radius,radius),p);}
    public void drawLine(float x,float y,float x2,float y2,Paint p){
        save();translate(x,y);matrix.rotate((float)Math.atan2(y2-y,x2-x));
        Paint fill=new Paint();fill.color=p.color;
        drawRect(new Rect(0,-p.stroke/2,(float)Math.hypot(x2-x,y2-y),p.stroke),fill);restore();
    }
    public void drawArc(float x,float y,float right,float bottom,float start,float sweep,boolean center,Paint p){
        int n=Math.max(1,(int)Math.ceil(Math.abs(sweep)/5));float ax=0,ay=0;
        for(int i=0;i<=n;i++){
            double a=Math.toRadians(start+sweep*i/n);
            float bx=(x+right+(right-x)*(float)Math.cos(a))/2,by=(y+bottom+(bottom-y)*(float)Math.sin(a))/2;
            if(i>0)drawLine(ax,ay,bx,by,p);ax=bx;ay=by;
        }
    }
    public void drawImageRect(Image image,Rect dst){drawImageRect(image,Rect.makeWH(image.w,image.h),dst,null);}
    public void drawImageRect(Image image,Rect src,Rect dst){drawImageRect(image,src,dst,null);}
    public void drawImageRect(Image image,Rect src,Rect dst,Paint p,boolean strict){drawImageRect(image,src,dst,p);}
    public void drawImageRect(Image image,Rect src,Rect dst,Paint p){
        if(image.id==0){
            image.id=texture();
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,image.w,image.h,0,GL_RGBA,GL_UNSIGNED_BYTE,image.pixels);
        }
        bind(image.id);
        quad(new RRect(dst,0,0,0,0),p==null?WHITE:p,1,src.x/image.w,src.y/image.h,src.w/image.w,src.h/image.h);
    }
    private Tile rasterize(Key key,float scale){
        var info=key.face.info;
        try(MemoryStack stack=MemoryStack.stackPush()){
            var x=stack.mallocInt(1);var y=stack.mallocInt(1);var right=stack.mallocInt(1);var bottom=stack.mallocInt(1);
            stbtt_GetGlyphBitmapBox(info,key.glyph,scale,scale,x,y,right,bottom);
            int w=right.get(0)-x.get(0)+2,h=bottom.get(0)-y.get(0)+2;
            if(w<=2||h<=2||w>ATLAS||h>ATLAS)return new Tile(0,0,0,0,0,0);
            if(penX+w>ATLAS){penX=0;penY+=row;row=0;}
            if(penY+h>ATLAS){flush();tiles.clear();penX=penY=row=0;}
            ByteBuffer bitmap=BufferUtils.createByteBuffer(w*h);
            bitmap.position(w+1);
            stbtt_MakeGlyphBitmap(info,bitmap,w-2,h-2,w,scale,scale,key.glyph);
            bitmap.rewind();
            glTexSubImage2D(GL_TEXTURE_2D,0,penX,penY,w,h,GL_RED,GL_UNSIGNED_BYTE,bitmap);
            Tile tile=new Tile(penX,penY,w,h,x.get(0)-1,y.get(0)-1);
            penX+=w;row=Math.max(row,h);return tile;
        }
    }
    public void drawString(String text,float x,float y,Font font,Paint p){
        if(font.scale<=0||alpha<=0)return;
        bind(atlas);
        int height=Math.clamp((int)Math.ceil(font.scale*(font.face.ascent-font.face.descent)*zoom()/8)*8,24,160);
        float scale=stbtt_ScaleForPixelHeight(font.face.info,height),ratio=font.scale/scale;
        for(int i=0;i<text.length();){
            int cp=text.codePointAt(i);i+=Character.charCount(cp);
            Glyph g=font.face.glyph(cp);Key key=new Key(font.face,g.index,height);
            Tile t=tiles.get(key);
            if(t==null){t=rasterize(key,scale);tiles.put(key,t);}
            if(t.w>0)quad(RRect.makeXYWH(x+t.dx*ratio,y+t.dy*ratio,t.w*ratio,t.h*ratio,0),p,2,
                (float)t.x/ATLAS,(float)t.y/ATLAS,(float)t.w/ATLAS,(float)t.h/ATLAS);
            x+=g.advance*font.scale;
        }
    }
}
