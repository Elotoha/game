package fr.elotoha.caldera;

import static java.lang.Math.*;
import static fr.elotoha.caldera.Arena.*;

/** One articulated skeleton for rendering, projectile interception and contact. */
final class Kraken {
    static final int LINKS=8, GUARD=0, CLAW=1, EMITTER=2;
    static final float STEP=(float)(PI/3);
    static final class Arm extends Body {
        final Body[] joints=new Body[LINKS+1];
        final int index,role;
        float heading, clock, extension, cover;
        Arm(int id) {
            index=id;
            role=id%3;
            kind=BOSS;
            for(int j=0;j<=LINKS;j++) {
                Body p=joints[j]=new Body();
                p.kind=BOSS;
                p.r=j==LINKS?22:14-j*.58f;
            }
        }
        Body tip() {return joints[LINKS];}
    }
    final Arm[] arms=new Arm[6];
    Arm guard;
    float opening,age;
    Kraken() {
        for(int i=0;i<6;i++) arms[i]=new Arm(i);
    }

    void reset(Arena g) {
        age=opening=0;
        guard=null;
        for(Arm a:arms) {
            a.hp=a.maxHp=a.role==GUARD?40:29;
            a.heading=g.boss.angle+STEP*a.index;
            a.clock=1.6f+a.index*.8f;
            a.cover=a.extension=a.flash=0;
        }
        step(g,0);
    }
    static float turn(float d,float limit) {
        return max(-limit,min(limit,delta(d,6*STEP)));
    }

    void step(Arena g,float dt) {
        Body b=g.boss;
        age+=dt;
        opening=max(0,opening-dt);
        float dx=g.ship.x-b.x,dy=g.ship.y-b.y;
        if(!b.entering) {
            dx=delta(dx,g.width);
            dy=delta(dy,H);
        }
        float bearing=(float)atan2(dy,dx);
        // Hysteresis keeps the two neighbouring arms from swapping every frame.
        float best=Float.MAX_VALUE;
        Arm next=null;
        for(Arm a:arms) if(a.hp>0) {
            float cost=abs(turn(bearing-b.angle-STEP*a.index,4));
            if(a==guard) cost-=.32f;
            if(a.role==GUARD) cost-=.23f;
            if(cost<best) { best=cost; next=a; }
        }
        guard=next;
        if(!b.entering) {
            float target=guard==null?bearing:bearing-STEP*guard.index;
            b.angle+=turn(target-b.angle,dt*(.76f+.17f*g.phase));
            float speed=guard==null?165:60+g.phase*14;
            b.vx+=(cos(bearing)*speed-b.vx)*dt*1.65f;
            b.vy+=(sin(bearing)*speed-b.vy)*dt*1.65f;
        }
        for(Arm a:arms) {
            if(a.hp<=0) continue;
            a.flash=max(0,a.flash-dt);
            boolean defending=a==guard && opening<=0;
            a.cover+=turn((defending?1:0)-a.cover,dt*4);
            float base=b.angle+STEP*a.index;
            float sway=(float)sin(age*2+a.index*2);
            boolean active=!b.entering && !defending && a.role!=GUARD;
            if(active) a.clock-=dt;
            else a.clock=max(.85f,a.clock);
            boolean striking=active && a.clock<.72f;
            float reach=striking && a.role==CLAW?1:0;
            a.extension+=turn(reach-a.extension,dt*3);
            float target=defending?bearing:striking?bearing:base+sway*.34f;
            target=base+turn(target-base,defending?1.12f:striking?1.55f:.48f);
            a.heading+=turn(target-a.heading,dt*(defending?3.5f:2.4f));
            float x=b.x+57*(float)cos(base),y=b.y+57*(float)sin(base);
            for(int j=0;j<=LINKS;j++) {
                Body p=a.joints[j];
                p.x=x;p.y=y;p.entering=b.entering;
                float t=j/(float)LINKS;
                float curl=(float)sin(t*5+age*2+a.index)*.62f;
                p.angle=defending?a.heading+turn(a.heading-base,1.3f)*.51f:
                    a.heading+curl*(1-a.extension)+turn(base-a.heading,2)*max(0,1-t*4);
                float length=17+a.extension*9-5*a.cover;
                x+=length*cos(p.angle);
                y+=length*sin(p.angle);
            }
            Body tip=a.tip();
            tip.r=21+12*a.cover;
            if(defending) tip.angle=a.heading;
            a.x=(tip.x+g.width)%g.width;a.y=(tip.y+H)%H;a.r=tip.r;
            if(active && a.clock<=0) {
                float ax=delta(g.ship.x-tip.x,g.width),ay=delta(g.ship.y-tip.y,H);
                if(a.role==EMITTER) g.emit(tip,(float)atan2(ay,ax));
                else if(hypot(ax,ay)<170 && g.power[2]<=0) {
                    g.pushX-=ax*2.7f;
                    g.pushY-=ay*2.7f;
                    g.burst(tip,14,2);
                }
                a.clock=(a.role==CLAW?4.1f:6.4f)-g.phase*.49f;
            }
        }
    }

    void damage(Arena g,Arm a,int amount) {
        a.flash=.075f;
        a.hp=max(0,a.hp-amount);
        if(a.hp>0) return;
        if(g.beamTarget==a) g.stopBeam(true);
        if(a==guard) {guard=null;opening=.48f;}
        for(int j=2;j<=LINKS;j+=3) {
            Body p=a.joints[j];
            g.explode(p,28+j*4);
            g.burst(p,15,2);
        }
        g.score+=750;
        g.shake=max(g.shake,5);
        g.sound(BREAK,a.tip().x,.78f);
        g.feedback(35);
    }
    boolean intercept(Arena g,Body shot) {
        for(Arm a:arms) if(a.hp>0) for(Body p:a.joints) {
            if(g.distance(shot,p)>p.r+(shot.kind==PLASMA?14:3)) continue;
            damage(g,a,g.shotDamage(shot));
            g.burst(shot,5,2);
            return true;
        }
        return false;
    }
    void contact(Arena g) {
        for(Arm a:arms) if(a.hp>0) for(Body p:a.joints) {
            if(g.distance(g.ship,p)>p.r+17) continue;
            if(g.power[2]>0) {
                damage(g,a,8);
                g.grace=.55f;
            } else g.impact(p);
            return;
        }
    }
}
