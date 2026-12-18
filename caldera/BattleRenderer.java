package fr.elotoha.caldera;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLUtils;
import java.io.*;
import java.nio.*;
import static android.opengl.GLES30.*;
import static fr.elotoha.caldera.BattleMesh.*;

/** Top-down orthographic combat, using a second projection for the solar depth map. */
final class BattleRenderer {
    private static final int SW=1536,SH=960;
    private final AssetManager assets;
    private final BattleMesh mesh=new BattleMesh();
    private final int[] textures=new int[4];
    private final int program,vao,fbo,pose,angles,state,view,sky,pass,lit,lights,wave,wells,wellCount;
    private int region=-1;

    private int uniform(String s) {return glGetUniformLocation(program,s);}
    BattleRenderer(AssetManager assets,int program) {
        this.assets=assets;
        this.program=program;
        glUseProgram(program);
        pose=uniform("pose");angles=uniform("angles");state=uniform("state");
        view=uniform("view");sky=uniform("sky");pass=uniform("pass");
        wells=uniform("wells[0]");wellCount=uniform("wellCount");
        wave=uniform("wave");lit=uniform("lit");lights=uniform("lights[0]");
        glUniform1i(uniform("spaceMap"),0);
        glUniform1i(uniform("planet"),1);
        glUniform1i(uniform("depthMap"),2);
        glUniform1i(uniform("grain"),3);
        int[] id=new int[1];
        glGenVertexArrays(1,id,0);
        vao=id[0];
        glBindVertexArray(vao);
        glGenBuffers(1,id,0);
        glBindBuffer(GL_ARRAY_BUFFER,id[0]);
        FloatBuffer data=ByteBuffer.allocateDirect(mesh.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        data.put(mesh.packed());
        ((Buffer)data).flip();
        glBufferData(GL_ARRAY_BUFFER,mesh.size*4,data,GL_STATIC_DRAW);
        for(int i=0;i<3;i++) {
            glEnableVertexAttribArray(i);
            glVertexAttribPointer(i,i==2?4:3,GL_FLOAT,false,STRIDE*4,i*12);
        }
        glBindVertexArray(0);
        glGenTextures(4,textures,0);
        glActiveTexture(GL_TEXTURE3);
        glBindTexture(GL_TEXTURE_3D,textures[3]);
        byte[] grain=new byte[64*64*64*3];
        new java.util.Random(43).nextBytes(grain);
        ByteBuffer noise=ByteBuffer.allocateDirect(grain.length);
        noise.put(grain);
        ((Buffer)noise).flip();
        glTexImage3D(GL_TEXTURE_3D,0,GL_RGB8,64,64,64,0,GL_RGB,GL_UNSIGNED_BYTE,noise);
        glGenerateMipmap(GL_TEXTURE_3D);
        glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        texture(2);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_MODE,GL_COMPARE_REF_TO_TEXTURE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_FUNC,GL_LEQUAL);
        glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,SW,SH,0,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,null);
        glGenFramebuffers(1,id,0);
        fbo=id[0];
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,textures[2],0);
        glDrawBuffers(1,new int[]{GL_NONE},0);
        glReadBuffer(GL_NONE);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
            throw new IllegalStateException("Shadow framebuffer");
        glBindFramebuffer(GL_FRAMEBUFFER,0);
    }
    private void texture(int unit) {
        glActiveTexture(GL_TEXTURE0+unit);
        glBindTexture(GL_TEXTURE_2D,textures[unit]);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
    }
    private void image(int unit,String path) {
        texture(unit);
        try(InputStream s=assets.open(path)) {
            Bitmap b=BitmapFactory.decodeStream(s);
            GLUtils.texImage2D(GL_TEXTURE_2D,0,b,0);
            b.recycle();
        } catch(IOException e) {throw new IllegalStateException(path,e);}
    }
    private void batch(BattleFrame f,int mode,int begin,int end) {
        glUniform1i(pass,mode);
        float[] d=f.calls;
        for(int i=begin;i<end;i+=BattleFrame.STEP) {
            int m=(int)d[i];
            glUniform4fv(pose,1,d,i+1);
            glUniform3fv(angles,1,d,i+5);
            glUniform2fv(state,1,d,i+8);
            glDrawArrays(GL_TRIANGLES,mesh.start[m],mesh.count[m]);
        }
    }
    void render(BattleFrame f,int width,int height) {
        glUseProgram(program);
        glBindVertexArray(vao);
        if(region!=f.region) {
            region=f.region;
            image(0,"space"+region+".jpg");
            image(1,"world"+region+".webp");
        }
        glUniform4f(view,f.width,f.clock,f.dx,f.dy);
        glUniform4f(sky,f.drift,f.lift,region,region==4?215:region==1?160:region==3?223:315);
        glUniform4f(wave,f.waveX,f.waveY,f.waveRadius,f.waveStrength);
        glUniform1i(wellCount,f.wellCount);
        if(f.wellCount>0) glUniform4fv(wells,f.wellCount,f.wells,0);
        glUniform1i(lit,f.lit);
        if(f.lit>0) glUniform4fv(lights,f.lit,f.lights,0);
        glDisable(GL_BLEND);
        glActiveTexture(GL_TEXTURE2);
        glBindTexture(GL_TEXTURE_2D,0);
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        glViewport(0,0,SW,SH);
        glClear(GL_DEPTH_BUFFER_BIT);
        batch(f,0,0,f.solid);
        glBindFramebuffer(GL_FRAMEBUFFER,0);
        glBindTexture(GL_TEXTURE_2D,textures[2]);
        glViewport(0,0,width,height);
        glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
        glUniform1i(pass,1);
        glDrawArrays(GL_TRIANGLES,mesh.start[SCREEN],mesh.count[SCREEN]);
        batch(f,2,0,f.solid);
        glEnable(GL_BLEND);
        glDepthMask(false);
        batch(f,3,f.solid,f.end);
        glDepthMask(true);
        glBindVertexArray(0);
    }
}
