package fr.elotoha.caldera;

import static java.lang.Math.*;
import static fr.elotoha.caldera.TunnelMesh.*;

/** One simulation snapshot, in units of tunnel radius, with the ship at z=0. */
final class TunnelFrame {
    static final float FOCAL=1.68f, DISTANCE=1.04f, HEIGHT=.39f, HORIZON=.205f;
    static final int STEP=9;
    final float[] commands=new float[80*STEP];
    int end;
    final float[] occluder=new float[4];
    float t,journey,eyeX,eyeY;

    private void add(int type,float x,float y,float z,float scale,float pitch,float yaw,float roll,float cue) {
        commands[end++]=type;
        commands[end++]=x;commands[end++]=y;commands[end++]=z;commands[end++]=scale;
        commands[end++]=pitch;commands[end++]=yaw;commands[end++]=roll;commands[end++]=cue;
    }

    void copy(TunnelFrame f) {
        t=f.t;journey=f.journey;eyeX=f.eyeX;eyeY=f.eyeY;
        System.arraycopy(f.occluder,0,occluder,0,4);
        end=f.end;
        System.arraycopy(f.commands,0,commands,0,end);
    }

    void capture(Arena.Passage p) {
        end=0;
        journey=p.travel;t=p.time;
        // The small lateral lag is velocity based, even when hugging the wall.
        eyeX=p.x-.034f*p.vx;
        eyeY=p.y-HEIGHT-.012f*p.vy;
        float spacing=6/1.32f;
        for(float z=spacing-journey%spacing;z<12;z+=spacing) add(BRACE,0,0,z,1,0,0,0,0);
        add(BRACE,0,0,-journey%spacing,1,0,0,0,0);
        occluder[3]=0;
        Arena.Body next=null;
        for(int i=0;i<p.gates.size();i++) {
            Arena.Body o=p.gates.get(i);
            if(o.kind==0 && o.life>0) { next=o;break; }
        }
        for(int i=p.gates.size()-1;i>=0;i--) {
            Arena.Body o=p.gates.get(i);
            if(o.life>11 || o.life<-.32f) continue;
            boolean aligned=Arena.Passage.aligned(o,p.x,p.y);
            if(o.kind==0) {
                add(GATE,o.x,o.y,o.life,o.r,0,0,t*.59f,
                    o==next?(aligned?2:1):o.life<=0 && p.success>0?2:0);
            } else {
                if(o.life>-.25f && o.life<2.8f) {
                    occluder[0]=o.x;occluder[1]=o.y;occluder[2]=o.life;occluder[3]=o.r;
                }
                int variant=(int)(abs(o.angle)*7)%3;
                add(ROCK+variant,o.x,o.y,o.life,o.r,t*1.52f+o.angle,t*.91f,o.angle+t*.61f,aligned?1:0);
            }
        }
        if(next!=null) {
            float z=max(.63f,next.life)-.05f;
            add(AIM,p.x,p.y,z,(DISTANCE+z)*.035f,0,0,0,
                Arena.Passage.aligned(next,p.x,p.y)?2:1);
        }
        for(int i=0;i<p.bolts.size();i++) {
            Arena.Body b=p.bolts.get(i);
            add(BOLT,b.x,b.y,b.life,1,0,0,0,0);
        }
        if(p.flash>0) {
            float age=1-p.flash/.32f;
            for(int i=0;i<24;i++) {
                float a=i*2.4f, r=age*(.28f+.087f*(i%6));
                add(SPARK,p.hitX+r*(float)cos(a),p.hitY+r*(float)sin(a),
                    p.hitZ+r*(float)sin(7*a),.14f*(1-age),a,age*9,-a,0);
            }
        }
        add(SHIP,p.x,p.y,0,1,.135f-.064f*p.vy,-.065f*p.vx,.255f*p.vx,0);
    }
}
