package fr.elotoha.caldera;

import static fr.elotoha.caldera.Arena.*;
import static fr.elotoha.caldera.BattleMesh.*;
import static java.lang.Math.*;

/** Compact scene snapshot. No game state is read from the rendering thread. */
final class BattleFrame {
    static final int STEP=10, LIGHTS=8;
    final float[] calls=new float[STEP*768], lights=new float[4*LIGHTS];
    final float[] wells=new float[8*4];
    int end,solid,region,lit,wellCount;
    float waveX,waveY,waveRadius,waveStrength;
    float width,clock,dx,dy,drift,lift;

    void copy(BattleFrame f) {
        wellCount=f.wellCount;
        System.arraycopy(f.wells,0,wells,0,wellCount*4);
        end=f.end;solid=f.solid;region=f.region;lit=f.lit;
        waveX=f.waveX;waveY=f.waveY;waveRadius=f.waveRadius;waveStrength=f.waveStrength;
        width=f.width;clock=f.clock;dx=f.dx;dy=f.dy;drift=f.drift;lift=f.lift;
        System.arraycopy(f.calls,0,calls,0,end);
        System.arraycopy(f.lights,0,lights,0,lit*4);
    }

    private void draw(int mesh,float x,float y,float z,float r,float pitch,float yaw,float roll,float kind,float flash) {
        if(end>=calls.length || r<=0) return;
        calls[end++]=mesh;
        calls[end++]=x;calls[end++]=y;calls[end++]=z;calls[end++]=r;
        calls[end++]=pitch;calls[end++]=yaw;calls[end++]=roll;
        calls[end++]=kind;calls[end++]=flash;
    }

    private void object(Body b,int mesh,float z,float r,float pitch,float yaw,float roll,float flash) {
        instance(b,mesh,z,r,pitch,yaw,roll,b.kind,flash);
    }
    private void instance(Body b,int mesh,float z,float r,float pitch,float yaw,float roll,int kind,float flash) {
        float x=b.entering?b.x:(b.x+width)%width,y=b.entering?b.y:(b.y+H)%H;
        float reach=r*1.22f;
        float ox=b.entering?0:x<reach?width:x>width-reach?-width:0;
        float oy=b.entering?0:y<reach?H:y>H-reach?-H:0;
        for(int i=0;i<=(ox==0?0:1);i++) for(int j=0;j<=(oy==0?0:1);j++)
            draw(mesh,x+i*ox,y+j*oy,z,r,pitch,yaw,roll,kind,flash);
    }

    private void light(float x,float y,float range,float heat) {
        if(lit>=LIGHTS || range<8) return;
        int n=4*lit++;
        lights[n]=x;lights[n+1]=y;lights[n+2]=range;lights[n+3]=heat;
    }
    void capture(Arena g,float t,float sx,float sy,float px,float py) {
        width=g.width;clock=t;dx=sx;dy=sy;
        drift=28*(float)sin(t*.073+px*.0006);
        lift=20*(float)cos(t*.061+py*.0007);
        region=max(0,((g.recap>0?g.completed:g.sector)-1)/5)%6;
        end=lit=wellCount=0;
        Body ship=g.ship;
        if(g.hull>0) {
            float bank=(float)(ship.vy*cos(ship.angle)-ship.vx*sin(ship.angle))*.0013f;
            object(ship,g.weapons>0?GUNSHIP:FIGHTER,102,36,bank,.045f,ship.angle,0);
        }
        for(int i=0;i<g.rocks.size();i++) {
            Body b=g.rocks.get(i);
            float flash=min(1,b.flash*15);
            if(b.kind<STAR) {
                if(b.singularity) {
                    int k=4*wellCount++;
                    wells[k]=b.x;wells[k+1]=b.y;wells[k+2]=b.r;wells[k+3]=b.entering?1:0;
                    instance(b,g.theme*9,0,b.r,b.angle*.74f,b.angle*.46f,b.angle,-10,0);
                } else object(b,g.theme*9,0,b.r,b.angle*.74f,b.angle*.46f,b.angle,flash);
            } else if(b.kind==STAR) {
                object(b,STARFISH,38,b.r,.3f*(float)sin(b.angle),0,b.angle,flash);
            } else if(b.krakenHull) {
                object(b,CORE,23,b.r,0,0,b.angle,flash);
                for(Kraken.Arm a:g.hydra.arms) if(a.hp>0) {
                    for(int j=0;j<=Kraken.LINKS;j++) {
                        Body p=a.joints[j];
                        boolean tip=j==Kraken.LINKS;
                        int model=!tip?VERTEBRA:p.r>25 || a.role==Kraken.GUARD?SHIELD:a.role==Kraken.CLAW?PINCER:DISH;
                        float warning=tip && a.clock<.72f?.4f*(1+(float)sin(t*36)):0;
                        object(p,model,9+j*2,p.r,.15f*(float)sin(t*3+j),0,p.angle,
                            max(warning,min(1,a.flash*14)));
                    }
                }
            }
        }
        if(g.wreck!=null && g.wreck.krakenHull)
            object(g.wreck,CORE,24,g.wreck.r*min(1,g.collapse*2),0,0,g.wreck.angle,0);
        for(int i=g.debris.size()-1;i>=max(0,g.debris.size()-108);i--) {
            Body p=g.debris.get(i);
            float fade=min(1,p.life*2);
            float a=p.angle;
            object(p,p.texture*9+max(1,p.variant),0,p.r*fade,a*.74f,a*.46f,a,0);
        }
        if(region==3) for(int i=1;i<=7;i++) {
            float x=(width+(i*234.7f-t*6)%width)%width;
            draw(i%2==0?STARFISH:FIGHTER,x,(i*183)%600,-170,32,t*.34f+i,i*5,i+t*.42f,-1,0);
        }
        solid=end;
        waveStrength=0;
        for(int i=g.blasts.size()-1;i>=max(0,g.blasts.size()-10);i--) {
            Body p=g.blasts.get(i);
            float r=p.r*(1.55f-p.life);
            if(p.r>105 && p.life>waveStrength) {
                waveX=p.x;waveY=p.y;
                waveStrength=p.life;
                waveRadius=p.r*1.7f*(float)sqrt(1-p.life);
            }
            if(p.r>=45) draw(SCREEN,p.x,p.y,0,r,0,0,p.angle,p.kind,p.life);
            if(p.life>.37f) light(p.x,p.y,p.r*p.life*2.7f,p.kind==DIAMOND?-.95f:1.55f*p.life);
        }
        if(g.beamLength>0) {
            float x=(float)cos(ship.angle),y=(float)sin(ship.angle);
            light(ship.x+g.beamLength*x,ship.y+g.beamLength*y,120+g.beamCharge*80,-1.7f);
            light(ship.x+48*x,ship.y+48*y,95,-1);
        }
        if(g.kraken && g.boss!=null) {
            Body b=g.boss;
            light(b.x,b.y,82,.48f);
            instance(b,SCREEN,180,92,0,0,0,-1,.88f);
            for(Kraken.Arm a:g.hydra.arms) if(a.hp>0) {
                Body p=a.tip();
                float size=p.r*(a.cover>0?1.84f:1.38f);
                int glow=a.cover>0?-2:a.role==Kraken.EMITTER?-3:a.role==Kraken.CLAW?-4:-5;
                instance(p,SCREEN,180,size,0,0,p.angle,glow,a.cover);
            }
        }
        for(int i=g.shots.size()-1;i>=0;i--) {
            Body p=g.shots.get(i);
            if(p.kind==0 || p.kind==NOVA || p.kind==PLASMA) {
                float angle=(float)atan2(p.vy,p.vx);
                draw(SCREEN,p.x,p.y,154,32,0,0,angle,p.kind==0?-6:p.kind==NOVA?-7:-8,0);
            }
            boolean hot=p.kind==PLASMA || p.kind==FLAME || p.kind==MISSILE;
            light(p.x,p.y,hot?117:86,hot?.94f:-.78f);
        }
    }
}
