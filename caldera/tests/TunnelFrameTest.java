package fr.elotoha.caldera;

import static java.lang.Math.*;
import static fr.elotoha.caldera.TunnelMesh.*;

class TunnelFrameTest {
    public static void main(String[] args) {
        TunnelMesh m=new TunnelMesh();
        for(int n:m.count) assert n>0 && n%3==0;
        float[] data=m.packed();
        for(float f:data) assert Float.isFinite(f);
        for(int k=ROCK;k<=ROCK+2;k++) {
            float near=0,far=0;
            for(int i=m.start[k];i<m.start[k]+m.count[k];i++) {
                float z=data[i*STRIDE+2];
                near=min(z,near);far=max(z,far);
            }
            assert near<-.65f && far>.65f;
        }
        Arena g=new Arena();
        g.width=1200;
        TunnelFrame frame=new TunnelFrame(),copy=new TunnelFrame();
        g.train();
        g.firing=true;
        for(int tick=0;tick<2400 && g.warp.active;tick++) {
            g.thrustX=(float)cos(tick*.017);
            g.thrustY=(float)sin(tick*.017);
            g.warp.energy=5;
            g.update(1f/120);
            frame.capture(g.warp);
            copy.copy(frame);
            int i=copy.end-TunnelFrame.STEP;
            assert copy.commands[i]==SHIP;
            float dx=copy.commands[i+1]-copy.eyeX;
            float dy=copy.commands[i+2]-copy.eyeY;
            float k=TunnelFrame.FOCAL/TunnelFrame.DISTANCE;
            float screenY=.5f*(1+dy*k-TunnelFrame.HORIZON);
            assert abs(dx*k)<.10f && screenY>.68f && screenY<.75f;
            assert copy.end<copy.commands.length;
            for(int j=0;j<copy.end;j++) assert Float.isFinite(copy.commands[j]);
        }
    }
}
