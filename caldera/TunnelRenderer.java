package fr.elotoha.caldera;

import android.content.res.AssetManager;
import android.opengl.GLSurfaceView;
import java.io.*;
import java.nio.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import static android.opengl.GLES30.*;
import static java.lang.Math.*;
import static fr.elotoha.caldera.TunnelMesh.*;

/** GPU scene underneath Flight's transparent HUD, with no simulation on the GL thread. */
final class TunnelRenderer implements GLSurfaceView.Renderer {
    private final AssetManager assets;
    private TunnelMesh mesh;
    private BattleRenderer battle;
    private final BattleFrame combat=new BattleFrame(), scene=new BattleFrame();
    private boolean inCombat;
    private int width,height;
    synchronized void submitBattle(Arena g,float t,float sx,float sy,float px,float py) {
        combat.capture(g,t,sx,sy,px,py);
        inCombat=true;
    }
    private int program,buffer,pose,rotation,cue,eye,time,travel,projection,occluder;
    private final float[] camera={
        1,0,0,0, 0,-TunnelFrame.FOCAL,0,0, 0,TunnelFrame.HORIZON,1.008f,1, 0,0,-.12f,0
    };
    private final TunnelFrame pending=new TunnelFrame(),frame=new TunnelFrame();
    TunnelRenderer(AssetManager assets) { this.assets=assets; }

    synchronized void submit(Arena.Passage p) {
        inCombat=false;
        pending.capture(p);
    }

    private synchronized boolean snapshot() {
        if(inCombat) scene.copy(combat);
        else frame.copy(pending);
        return inCombat;
    }

    private int shader(int type,String name) {
        StringBuilder text=new StringBuilder();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(assets.open(name),"UTF-8"))) {
            String s;
            while((s=in.readLine())!=null) text.append(s).append('\n');
        } catch(IOException e) {throw new IllegalStateException(e);}
        int shader=glCreateShader(type);
        glShaderSource(shader,text.toString());
        glCompileShader(shader);
        int[] ok=new int[1];
        glGetShaderiv(shader,GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0) throw new IllegalStateException(name+" "+glGetShaderInfoLog(shader));
        return shader;
    }

    private int link(String name) {
        int vs=shader(GL_VERTEX_SHADER,name+".vert"),fs=shader(GL_FRAGMENT_SHADER,name+".frag");
        int program=glCreateProgram();
        glAttachShader(program,vs);glAttachShader(program,fs);
        glLinkProgram(program);
        int[] tmp=new int[1];
        glGetProgramiv(program,GL_LINK_STATUS,tmp,0);
        if(tmp[0]==0) throw new IllegalStateException(glGetProgramInfoLog(program));
        glDeleteShader(vs);glDeleteShader(fs);
        return program;
    }
    @Override public void onSurfaceCreated(GL10 unused,EGLConfig config) {
        battle=new BattleRenderer(assets,link("battle"));
        program=link("tunnel");
        int[] tmp=new int[1];
        glUseProgram(program);
        pose=glGetUniformLocation(program,"pose");
        rotation=glGetUniformLocation(program,"rotation");
        cue=glGetUniformLocation(program,"cue");
        eye=glGetUniformLocation(program,"eye");
        occluder=glGetUniformLocation(program,"occluder");
        time=glGetUniformLocation(program,"time");
        travel=glGetUniformLocation(program,"travel");
        projection=glGetUniformLocation(program,"projection");
        if(mesh==null) mesh=new TunnelMesh();
        FloatBuffer data=ByteBuffer.allocateDirect(mesh.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        data.put(mesh.packed());
        ((Buffer)data).flip();
        glGenBuffers(1,tmp,0);
        buffer=tmp[0];
        glBindBuffer(GL_ARRAY_BUFFER,buffer);
        glBufferData(GL_ARRAY_BUFFER,mesh.size*4,data,GL_STATIC_DRAW);
        for(int i=0;i<3;i++) {
            glEnableVertexAttribArray(i);
            glVertexAttribPointer(i,i==2?4:3,GL_FLOAT,false,STRIDE*4,i*12);
        }
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        glClearColor(.02f,.04f,.09f,1);
    }
    @Override public void onSurfaceChanged(GL10 unused,int width,int height) {
        this.width=width;
        this.height=height;
        glUseProgram(program);
        glViewport(0,0,width,height);
        camera[0]=TunnelFrame.FOCAL*height/max(1,width);
        glUniformMatrix4fv(projection,1,false,camera,0);
    }
    @Override public void onDrawFrame(GL10 unused) {
        if(snapshot()) {
            battle.render(scene,width,height);
            return;
        }
        glUseProgram(program);
        glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
        if(frame.end==0) return;
        glUniform4fv(occluder,1,frame.occluder,0);
        glUniform1f(time,frame.t);
        glUniform1f(travel,frame.journey);
        glUniform3f(eye,frame.eyeX,frame.eyeY,-TunnelFrame.DISTANCE);
        glUniform4f(pose,0,0,0,1);
        glUniform3f(rotation,0,0,0);
        glUniform1f(cue,0);
        glDrawArrays(GL_TRIANGLES,mesh.start[WALL],mesh.count[WALL]);
        glDrawArrays(GL_TRIANGLES,mesh.start[IRIS],mesh.count[IRIS]);
        float[] d=frame.commands;
        for(int j=0;j<frame.end;j+=TunnelFrame.STEP) {
            int m=(int)d[j];
            // Keep the hull readable as passed gates sweep behind the camera.
            if(m==SHIP) glClear(GL_DEPTH_BUFFER_BIT);
            glUniform4f(pose,d[j+1],d[j+2],d[j+3],d[j+4]);
            glUniform3f(rotation,d[j+5],d[j+6],d[j+7]);
            glUniform1f(cue,d[j+8]);
            glDrawArrays(GL_TRIANGLES,mesh.start[m],mesh.count[m]);
        }
    }
}
