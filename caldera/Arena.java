package fr.elotoha.caldera;

import java.util.ArrayList;
import java.util.Random;
import static java.lang.Math.*;

class Arena {
    static final float H = 600;
    static final int FIRE = 0, BREAK = 1, HIT = 2, ALARM = 3, VOICE = 4;
    static final String[] names = {"TRIDENT", "SURCHARGE", "BOUCLIER", "RÉPARATION", "MOTEUR", "PLASMA", "MISSILES", "LASER"};
    final Random random = new Random();
    final ArrayList<Body> rocks = new ArrayList<>(), shots = new ArrayList<>(),
        sparks = new ArrayList<>(), items = new ArrayList<>();
    final Body ship = new Body();
    float width, thrustX, thrustY, cooldown, grace, shake, banner, comboTime;
    float[] power = new float[names.length];
    int hull, score, sector, kills, combo;
    boolean firing, incoming;
    float aim, remaining, enemyDelay, missileDelay, rumbleDelay;
    int engine, theme, drops;
    static final int HUNTER=4, LASER=7, BOT=7;
    final ArrayList<Tremor> tremors=new ArrayList<>();
    float pushX, pushY, beamLength, beamCharge, beamDamage, missTime;
    boolean beamLocked;
    Body beamTarget;
    int squad;
    boolean frost;
    static final String[] bosses={"COLOSSE","GLACIER"};
    static final int CARGO=5, BOSS=6, FLAME=7;
    static final String[] modules={"","CANONS LATÉRAUX","TOURELLE THERMIQUE","ONDE DE CHOC"};
    final ArrayList<Body> debris=new ArrayList<>();
    final Body pulse=new Body();
    Body boss;
    int weapons, bossHealth, waveId;
    float flameAngle, burstLeft, ramTime, ramAngle, flameDelay, pulseDelay;
    static final String[] hunters={"TRAQUEUR","VIPÈRE","VORTEX","SISMIQUE","RUCHE"};
    int variant;
    float cargoDelay;
    Body cargo;
    final ArrayList<Body> blasts=new ArrayList<>();

    static final int STAR=3, MOTOR=4, PLASMA=5, MISSILE=6;
    static final int[] rewards={MOTOR,LASER,2,PLASMA,1,MISSILE,3,0};
    static final String[] themes={"MAGMA","CRISTAL","BASALTE"};

    static class Body {
        float x, y, vx, vy, r, angle, spin, life, flash;
        int kind, hp, maxHp, lastWave, texture;
        float protection;
        boolean entering;
        Body parent, drone;
        float chargeTime, chargeAngle, timer;
        int variant;
        void move(float dt, float width) {
            protection -= dt;
            if(entering) {
                x += vx*dt;
                y += vy*dt;
                entering = x<r || x>width-r || y<r || y>H-r;
            } else {
                x = (x + vx*dt + width) % width;
                y = (y + vy*dt + H) % H;
            }
            angle += spin*dt;
            flash = max(0, flash-dt);
            life -= dt;
        }
    }

    void sound(int id, float x, float pitch) {}

    static float delta(float d, float size) {
        return d - round(d/size)*size;
    }

    float distance(Body a, Body b) {
        if(a.entering || b.entering) return (float)hypot(a.x-b.x,a.y-b.y);
        return (float)hypot(delta(a.x-b.x,width), delta(a.y-b.y,H));
    }

    void start() { start(1); }

    void start(int level) {
        ship.x = width/2;
        ship.y = H/2;
        aim = ship.angle = -(float)PI/2;
        ship.vx = ship.vy = cooldown = comboTime = shake = 0;
        hull = 5;
        engine=min(3,(level-1)/2);
        drops=0;
        pushX=pushY=0;

        missileDelay = rumbleDelay = 0;
        score = kills = combo = 0;
        sector=level-1;
        power = new float[names.length];
        shots.clear();
        rocks.clear();
        sparks.clear();
        blasts.clear();
        debris.clear();
        items.clear();
        wave();
    }

    void wave() {
        sector++;
        weapons=min(3,sector-1);
        boss=null;
        ramTime=flameDelay=burstLeft=pulse.r=0;
        pulseDelay=3.5f;
        theme = (sector-1)%3;
        banner = 1.65f;
        cargo=null;
        cargoDelay=random.nextFloat()<.56f?10+random.nextFloat()*7:-1;
        stopBeam(false);
        tremors.clear();
        frost=sector%10==0;
        variant=random.nextInt(hunters.length);
        squad=sector%2==0 && sector%5!=0?STAR:HUNTER;
        remaining = max(30,44-sector*2);
        incoming = true;
        enemyDelay=sector>=2 && sector!=5?6:-1;
        if(sector%5==0) remaining=48;
        shots.clear();
        sparks.clear();
        shake=0;
        sound(ALARM,width/2,1);
    }

    void arrive(int type) {
        boolean enemy=type>=STAR;
        int count=enemy || sector%5==0?1:sector<4?2:3;
        if(type==STAR && sector>=4) count=sector>=8?4:3;
        int edge = random.nextInt(4);
        for(int i=0;i<count;i++) {
            Body b = new Body();
            float radius = type==BOSS?136:type==HUNTER?51:enemy?34:99-random.nextFloat()*3;
            float offset = .25f+random.nextFloat()*.5f;
            int side = (edge+i)%4;
            b.x = side==0?-radius:side==2?width+radius:width*offset;
            b.y = side==1?-radius:side==3?H+radius:H*offset;
            if(type==STAR && count>1) {
                float slot=i-(count-1)*.5f;
                b.x=width/2+slot*104;
                b.y=-radius-slot*slot*22;
            }
            b.entering = true;
            b.kind = enemy?type:min(i,min(2,sector-1));
            if(!enemy && sector==3 && i==1) b.kind=2;
            float speed = enemy?163:(32+min(40,sector*4))*(b.kind==1?1.55f:1);
            double direction = atan2(H/2-b.y,width/2-b.x);
            b.vx = speed*(float)cos(direction);
            b.vy = speed*(float)sin(direction);
            rock(b,radius);
            if(type==BOSS) {
                boss=b;
                bossHealth=385+min(220,sector*6);
                b.hp=bossHealth;
                b.spin=.65f;
            }
            if(type==HUNTER) {
                b.variant=variant;
                b.hp=b.maxHp=42+min(24,sector*3);
                b.spin=2.2f;
                b.timer=1.2f;
            }
        }
    }

    void rock(Body b, float radius) {
        b.r = radius;
        int strength = radius>65?20:radius>35?8:4;
        int hardness=b.kind==2?4:b.kind==1?2:1;
        b.hp = b.kind==STAR?14:strength*hardness;
        b.maxHp=b.hp;
        b.angle = random.nextFloat()*6.28f;
        b.spin = b.kind==STAR?4:(random.nextBoolean()?1:-1)*(45+random.nextFloat()*30)/radius;
        rocks.add(b);
    }

    float mass(Body b) {
        return b.r*b.r*(b.kind==1?.65f:b.kind==2?1.45f:1);
    }

    void collide(Body a, Body b) {
        float dx = delta(b.x-a.x,width), dy = delta(b.y-a.y,H);
        float d = (float)hypot(dx,dy);
        float overlap = (a.r+b.r)*.88f-d;
        if (overlap<=0 || d==0) return;
        dx /= d;
        dy /= d;
        float ratio = mass(b)/(mass(a)+mass(b));
        float impulse = 1.86f*max(0,(a.vx-b.vx)*dx+(a.vy-b.vy)*dy);
        a.x -= dx*overlap*ratio;
        a.y -= dy*overlap*ratio;
        b.x += dx*overlap*(1-ratio);
        b.y += dy*overlap*(1-ratio);
        a.vx -= dx*impulse*ratio;
        a.vy -= dy*impulse*ratio;
        b.vx += dx*impulse*(1-ratio);
        b.vy += dy*impulse*(1-ratio);
    }

    void burst(Body source, int count, int color) {
        for(int i=0; i<count && sparks.size()<360; i++) {
            Body p = new Body();
            p.x = source.x;
            p.y = source.y;
            double direction = random.nextDouble()*2*PI;
            float speed = 30+random.nextFloat()*320;
            p.vx = (float)cos(direction)*speed;
            p.vy = (float)sin(direction)*speed;
            p.r = 1+random.nextFloat()*3;
            p.life = .12f+random.nextFloat()*.52f;
            p.kind = color;
            sparks.add(p);
        }
    }

    void explode(Body source,float radius) {
        Body blast=new Body();
        blast.x=source.x;
        blast.y=source.y;
        blast.r=radius;
        blast.angle=source.angle;
        blast.life=1;
        blasts.add(blast);
    }

    void effects(float dt) {
        for(int i=debris.size()-1;i>=0;i--) {
            Body chip=debris.get(i);
            chip.move(dt,width);
            if(chip.life<=0) debris.remove(i);
        }
        for(int i=blasts.size()-1;i>=0;i--) {
            Body blast=blasts.get(i);
            blast.life-=dt*(blast.r>120?.82f:1.42f);
            if(blast.life<=0) blasts.remove(i);
        }
        for(int i=sparks.size()-1; i>=0; i--) {
            Body p = sparks.get(i);
            p.move(dt,width);
            if(p.life<=0) sparks.remove(i);
        }
    }

    void transport() {
        cargo=new Body();
        cargo.kind=CARGO;
        cargo.entering=true; // No wrapping or collisions with the asteroid field.
        cargo.r=36;
        cargo.hp=38;
        float speed=sector==1?width/11:width/7;
        cargo.vx=random.nextBoolean()?speed:-speed;
        cargo.x=cargo.vx>0?-cargo.r:width+cargo.r;
        cargo.y=120+random.nextFloat()*360;
        rocks.add(cargo);
    }

    void destroy(Body b) {
        explode(b,32+b.r*1.17f);
        rocks.remove(b);
        if(b==beamTarget) stopBeam(true);
        if(b.parent!=null) {
            b.parent.drone=null;
            b.parent.timer=1.4f;
        }
        if(b.kind<STAR) {
            for(int i=0;i<8;i++) {
                Body chip=new Body();
                double angle=i*PI/4+random.nextFloat()*.6;
                float speed=130+random.nextFloat()*225;
                chip.kind=b.kind;
                chip.texture=theme;
                chip.x=b.x;
                chip.y=b.y;
                chip.vx=(float)cos(angle)*speed;
                chip.vy=(float)sin(angle)*speed;
                chip.r=5+random.nextFloat()*8;
                chip.angle=(float)angle;
                chip.spin=8+random.nextFloat()*9;
                chip.life=.35f+random.nextFloat()*.34f;
                debris.add(chip);
            }
        }
        combo = comboTime>0 ? min(8,combo+1):1;
        comboTime = 2.4f;
        score += combo*round(b.r)*5;
        shake = max(shake,b.r*.085f);
        if(rumbleDelay<=0) {
            sound(BREAK,b.x,1.04f-b.r*.002f);
            rumbleDelay=.28f;
        }
        burst(b,round(b.r),b.kind);
        if(b==cargo) {
            cargo=null;
            score+=1500;
            for(int bonus:new int[]{MISSILE,2}) {
                Body item=new Body();
                item.x=max(30,min(width-30,b.x));
                item.y=b.y+(bonus==MISSILE?32:-32);
                item.kind=bonus;
                item.life=13;
                items.add(item);
            }
            return;
        }
        if (++kills%3==1 || b.kind==STAR) {
            Body item = new Body();
            item.x = b.x;
            item.y = b.y;
            item.kind = rewards[drops++%rewards.length];
            if(item.kind==MOTOR && engine==3) item.kind=MISSILE;
            item.life = 11;
            items.add(item);
        }
        if(b==boss) {
            boss=null;
            score+=5000;
            hull=min(5,hull+1);
            return;
        }
        if(b.kind==HUNTER) return;
        if (b.r<35) return;
        double direction = atan2(b.vy,b.vx)+PI/2+random.nextDouble()-.5;
        for(int side : new int[]{-1,1}) {
            Body child = new Body();
            float dx = side*(float)cos(direction), dy = side*(float)sin(direction);
            child.x = b.x+dx*b.r*.5f;
            child.y = b.y+dy*b.r*.5f;
            child.vx = b.vx+dx*76;
            child.vy = b.vy+dy*76;
            child.kind = b.kind;
            child.protection = .58f;
            rock(child,b.r*.54f);
        }
    }

    void shoot(float angle,float lateral) {
        Body b = new Body();
        float dx = (float)cos(angle), dy = (float)sin(angle);
        b.x = ship.x+31*dx-lateral*dy;
        b.y = ship.y+31*dy+lateral*dx;
        b.vx = ship.vx+dx*800;
        b.vy = ship.vy+dy*800;
        b.life = .88f;
        if(power[PLASMA]>0) {
            b.kind=PLASMA;
            b.life=.47f;
        }
        shots.add(b);
    }

    void seek(Body missile, float dt) {
        Body target=null;
        float best=Float.MAX_VALUE;
        for(Body rock:rocks) {
            float d=distance(missile,rock);
            if(rock.protection<=0 && d<best) {
                best=d;
                target=rock;
            }
        }
        if(target!=null) {
            float dx=target.x-missile.x, dy=target.y-missile.y;
            if(!target.entering) {
                dx=delta(dx,width);
                dy=delta(dy,H);
            }
            float turn=delta((float)atan2(dy,dx)-missile.angle,(float)(2*PI));
            missile.angle+=max(-11*dt,min(11*dt,turn));
        }
        missile.vx=470*(float)cos(missile.angle);
        missile.vy=470*(float)sin(missile.angle);
    }

    // Lock the attack direction during the warning, then coast after the dash.
    void pilot(float dt) {
        float rotation=(3.4f+engine*1.6f)*dt;
        float turn=delta(aim-ship.angle,(float)(PI*2));
        ship.angle+=max(-rotation,min(rotation,turn));
        float acceleration=82+engine*95;
        ship.vx+=(thrustX*acceleration-ship.vx*.245f)*dt;
        ship.vy+=(thrustY*acceleration-ship.vy*.245f)*dt;
        float limit=max(1,(float)hypot(ship.vx,ship.vy)/(88+engine*81));
        ship.vx/=limit;
        ship.vy/=limit;
        ship.x+=pushX*dt;
        ship.y+=pushY*dt;
        pushX*=1-2.4f*dt;
        pushY*=1-2.4f*dt;
        ship.move(dt,width);
    }

    static class Tremor extends Body {
        final java.util.HashSet<Body> struck=new java.util.HashSet<>();
    }

    void emit(Body source,float angle) {
        Tremor orb=new Tremor();
        orb.x=source.x;
        orb.y=source.y;
        orb.life=3.1f;
        orb.vx=232*(float)cos(angle);
        orb.vy=232*(float)sin(angle);
        tremors.add(orb);
        sound(BREAK,orb.x,.76f);
    }

    void quakes(float dt) {
        for(int i=tremors.size()-1;i>=0;i--) {
            Tremor orb=tremors.get(i);
            orb.move(dt,width);
            if(orb.life<=0) {
                tremors.remove(i);
                continue;
            }
            float strength=orb.life/3.1f;
            orb.r=17+119*(1-strength);
            if(distance(ship,orb)<orb.r+16 && orb.struck.add(ship) && power[2]<=0) {
                pushX+=orb.vx*2.35f*strength;
                pushY+=orb.vy*2.35f*strength;
                shake=7*strength;
                if(grace<=0) {
                    hull--;
                    grace=.32f;
                    if(hull==0) {
                        explode(ship,163);
                        burst(ship,160,0);
                        sound(HIT,ship.x,.85f);
                    }
                }
            }
            for(Body rock:rocks) {
                if(rock.kind>=STAR || rock.entering || distance(orb,rock)>orb.r+rock.r*.75f) continue;
                if(orb.struck.add(rock)) {
                    float force=strength*min(1.7f,100/rock.r);
                    rock.vx+=orb.vx*force;
                    rock.vy+=orb.vy*force;
                    rock.spin*=-1;
                }
            }
        }
    }

    void stopBeam(boolean lock) {
        beamTarget=null;
        beamLength=beamCharge=beamDamage=missTime=0;
        beamLocked=lock;
    }

    void laser(float dt) {
        if(!firing || power[LASER]<=0) {
            stopBeam(false);
            return;
        }
        if(beamLocked) return;
        float dx=(float)cos(ship.angle), dy=(float)sin(ship.angle);
        float length=740;
        Body closest=null;
        for(Body b:rocks) {
            if(b.protection>0) continue;
            float x=b.x-ship.x, y=b.y-ship.y;
            float along=x*dx+y*dy, cross=x*dy-y*dx;
            float radius=b.r*.78f;
            if(along<=0 || abs(cross)>radius) continue;
            float contact=max(32,along-(float)sqrt(max(0,radius*radius-cross*cross)));
            if(contact<length) {
                length=contact;
                closest=b;
            }
        }
        beamLength=length;
        if(closest==null || (beamTarget!=null && closest!=beamTarget)) {
            // Reserve the accumulated charge for the original target only.
            missTime+=dt;
            float deadline=beamTarget==null?1:2;
            if(missTime>=deadline-.00001f) stopBeam(true);
            return;
        }
        missTime=0;
        beamTarget=closest;
        beamCharge=min(1,beamCharge+dt/1.65f);
        beamDamage+=dt*(2+89*beamCharge*beamCharge);
        if(beamDamage>=1) {
            closest.hp-=(int)beamDamage;
            beamDamage-=(int)beamDamage;
            closest.flash=.048f;
            if(closest.hp<=0) destroy(closest);
        }
    }

    void specialist(Body b,float dt,float dx,float dy) {
        float d=max(1,(float)hypot(dx,dy));
        float speed=d>310?95:d<200?-72:0;
        b.vx=(speed*dx-61*dy)/d;
        b.vy=(speed*dy+61*dx)/d;
        b.timer-=dt;
        if(b.timer>0) return;
        if(b.variant==3) {
            emit(b,(float)atan2(dy,dx));
            b.timer=3.35f;
        } else if(b.drone==null) {
            Body bot=new Body();
            bot.x=b.x;
            bot.y=b.y;
            bot.kind=BOT;
            bot.r=19;
            bot.hp=6;
            bot.parent=b;
            b.drone=bot;
            rocks.add(bot);
            b.timer=2.4f;
        }
    }

    void hunt(Body hunter,float dt) {
        float dx=delta(ship.x-hunter.x,width), dy=delta(ship.y-hunter.y,H);
        if(hunter.variant>=3) {
            specialist(hunter,dt,dx,dy);
            return;
        }
        if(hunter.variant==1) {
            hunter.chargeTime=(hunter.chargeTime+dt)%3;
            double pursuit=atan2(dy,dx)+1.08*sin(5*hunter.chargeTime);
            float speed=hunter.chargeTime<2.25f?252:58;
            hunter.vx+=(speed*cos(pursuit)-hunter.vx)*dt*6;
            hunter.vy+=(speed*sin(pursuit)-hunter.vy)*dt*6;
            return;
        }
        if(hunter.variant==2) {
            hunter.chargeTime=(hunter.chargeTime+dt)%4;
            float d=max(1,(float)hypot(dx,dy));
            float speed=hunter.chargeTime<2?132:55;
            hunter.vx=speed*dx/d;
            hunter.vy=speed*dy/d;
            if(hunter.chargeTime>=1.55f && hunter.chargeTime<3.65f && d<370 && power[2]<=0) {
                pushX-=dt*640*dx/d;
                pushY-=dt*640*dy/d;
            }
            return;
        }
        float previous=hunter.chargeTime;
        hunter.chargeTime=(hunter.chargeTime+dt)%3.8f;
        if(hunter.chargeTime<1.6f) {
            double course=atan2(delta(ship.y-hunter.y,H),delta(ship.x-hunter.x,width));
            hunter.vx+=(142*cos(course)-hunter.vx)*dt*4;
            hunter.vy+=(142*sin(course)-hunter.vy)*dt*4;
        } else if(hunter.chargeTime<2.35f) {
            if(previous<1.6f)
                hunter.chargeAngle=(float)atan2(delta(ship.y-hunter.y,H),delta(ship.x-hunter.x,width));
            hunter.vx=hunter.vy=0;
        } else if(hunter.chargeTime<3.12f) {
            hunter.vx=470*(float)cos(hunter.chargeAngle);
            hunter.vy=470*(float)sin(hunter.chargeAngle);
        } else {
            hunter.vx*=1-6*dt;
            hunter.vy*=1-6*dt;
        }
    }

    void ram(float dt) {
        float previous=ramTime;
        ramTime=(ramTime+dt)%5.2f;
        if(frost && previous<2.1f && ramTime>=2.1f)
            emit(boss,(float)atan2(delta(ship.y-boss.y,H),delta(ship.x-boss.x,width)));
        float dx=delta(ship.x-boss.x,width), dy=delta(ship.y-boss.y,H);
        if(ramTime<2.1f) {
            float d=max(1,(float)hypot(dx,dy));
            boss.vx=104*dx/d;
            boss.vy=104*dy/d;
        } else if(ramTime<3.25f) {
            if(previous<2.1f) ramAngle=(float)atan2(dy,dx);
            boss.vx=boss.vy=0;
        } else if(ramTime<4.2f) {
            boss.vx=435*(float)cos(ramAngle);
            boss.vy=435*(float)sin(ramAngle);
        } else {
            boss.vx*=1-5*dt;
            boss.vy*=1-5*dt;
        }
    }

    void flameTurret(float dt) {
        flameDelay-=dt;
        burstLeft=max(0,burstLeft-dt);
        if(flameDelay>0) return;

        Body target=null;
        float nearest=135;
        for(Body b:rocks) {
            if(b.protection>0) continue;
            float gap=distance(ship,b)-b.r*.75f;
            if(gap<nearest) {
                nearest=gap;
                target=b;
            }
        }
        if(target==null) {
            if(burstLeft>0) flameDelay=1.7f;
            burstLeft=0;
            return;
        }

        float dx=target.x-ship.x, dy=target.y-ship.y;
        if(!target.entering) {
            dx=delta(dx,width);
            dy=delta(dy,H);
        }
        float travel=max(0,nearest-24)/340;
        flameAngle=(float)atan2(dy+(target.vy-ship.vy)*travel,dx+(target.vx-ship.vx)*travel);
        if(burstLeft==0) burstLeft=.34f;
        flameDelay=burstLeft>.08f?.075f:1.7f;
        Body fire=new Body();
        fire.kind=FLAME;
        fire.angle=flameAngle;
        float ux=(float)cos(flameAngle), uy=(float)sin(flameAngle);
        fire.x=ship.x+24*ux;
        fire.y=ship.y+24*uy;
        fire.vx=ship.vx+340*ux;
        fire.vy=ship.vy+340*uy;
        fire.life=.34f;
        shots.add(fire);
    }

    void automaticWeapons(float dt) {
        if(weapons>=2) flameTurret(dt);
        if(weapons<3) return;
        pulseDelay-=dt;
        if(pulseDelay<=0) {
            pulseDelay=4.2f;
            pulse.x=ship.x;
            pulse.y=ship.y;
            pulse.r=1;
            waveId++;
            sound(BREAK,ship.x,1.42f);
        }
        if(pulse.r<=0) return;
        pulse.r+=600*dt;
        for(int i=rocks.size()-1;i>=0;i--) {
            Body b=rocks.get(i);
            float d=distance(b,pulse);
            if(b.lastWave==waveId || b.protection>0 || d>pulse.r+b.r*.75f) continue;
            b.lastWave=waveId;
            boolean massive=b.kind<STAR && b.r>65;
            b.flash=massive?.035f:.1f;
            if(!b.entering && b.kind<STAR) {
                float push=min(180,5800/b.r)/max(1,d);
                if(massive) push*=.05f;
                b.vx+=delta(b.x-pulse.x,width)*push;
                b.vy+=delta(b.y-pulse.y,H)*push;
                if(!massive) b.spin*=-1;
            }
            b.hp-=massive?1:5;
            if(b.hp<=0) destroy(b);
        }
        if(pulse.r>=300) pulse.r=0;
    }

    void update(float dt) {
        effects(dt);
        pilot(dt);
        rumbleDelay-=dt;
        missileDelay-=dt;
        if(incoming) {
            if(banner>dt) {
                banner-=dt;
                return;
            }
            incoming=false;
            banner=0;
            arrive(0);
            if(sector%5==0) arrive(BOSS);
            grace=2;
        }
        if(remaining>0) {
            float before=remaining;
            remaining=max(0,remaining-dt);
            if(before>1.5f && remaining<=1.5f) sound(ALARM,width/2,.84f);
            if(remaining==0) {
                arrive(HUNTER);
                if(sector>=8) {
                    int first=variant;
                    variant=(variant+1)%hunters.length;
                    arrive(HUNTER);
                    variant=first;
                }
            }
        }
        if(enemyDelay>0) {
            enemyDelay-=dt;
            if(enemyDelay<=0) {
                banner=1.5f;
                sound(ALARM,width/2,1.18f);
            }
        } else if(banner>0 && banner<=dt) {
            int overtimeVariant=variant;
            variant=sector%4==3?3:4;
            arrive(squad);
            variant=overtimeVariant;
        }
        if(power[MISSILE]>0 && missileDelay<=0) {
            Body missile=new Body();
            missile.x=ship.x;
            missile.y=ship.y;
            missile.kind=MISSILE;
            missile.angle=ship.angle;
            missile.life=2.6f;
            shots.add(missile);
            missileDelay=.52f;
        }
        grace -= dt;
        banner -= dt;
        comboTime -= dt;
        cooldown -= dt;
        shake = max(0,shake-26*dt);
        for(int i=0; i<power.length; i++) power[i] -= dt;
        automaticWeapons(dt);
        if (firing && power[LASER]<=0 && cooldown<=0) {
            cooldown = power[1]>0?.10f:.20f;
            shoot(ship.angle,0);
            if(weapons>=1) {
                shoot(ship.angle+.025f,-24);
                shoot(ship.angle-.025f,24);
            }
            if(power[0]>0) {
                shoot(ship.angle-.21f,0);
                shoot(ship.angle+.21f,0);
            }
            ship.vx -= 3*cos(ship.angle);
            ship.vy -= 3*sin(ship.angle);
            sound(FIRE,ship.x,.95f+random.nextFloat()*.13f);
        }
        if(cargoDelay>0) {
            float before=cargoDelay;
            cargoDelay-=dt;
            if(before>1.3f && cargoDelay<=1.3f) sound(ALARM,width/2,1.3f);
            if(cargoDelay<=0) transport();
        }
        if(cargo!=null) {
            cargo.x+=cargo.vx*dt;
            cargo.flash=max(0,cargo.flash-dt);
            if(cargo.x < -cargo.r || cargo.x > width+cargo.r) {
                rocks.remove(cargo);
                cargo=null;
            }
        }
        for(int i=items.size()-1; i>=0; i--) {
            Body p = items.get(i);
            p.move(dt,width);
            float d = distance(ship,p);
            if(d<112) {
                p.vx = delta(ship.x-p.x,width)*5;
                p.vy = delta(ship.y-p.y,H)*5;
            }
            if(d<35) {
                if(p.kind==MOTOR) engine=min(3,engine+1);
                if(p.kind==LASER) power[PLASMA]=0;
                if(p.kind==PLASMA) power[LASER]=0;
                power[p.kind] = p.kind==3?1.6f:p.kind==2?4:9;
                if(p.kind==3) hull = min(5,hull+1);
                sound(VOICE+p.kind,width/2,1);
                burst(p,24,1);
                items.remove(i);
            } else if(p.life<=0) items.remove(i);
        }
        for(int i=0; i<rocks.size(); i++) {
            Body b = rocks.get(i);
            if(b==cargo) continue;
            b.move(dt,width);
            if(b.entering) continue;
            if(b.kind==HUNTER) hunt(b,dt);
            if(b.kind==BOT) {
                b.angle=(float)atan2(delta(ship.y-b.y,H),delta(ship.x-b.x,width));
                b.vx=268*(float)cos(b.angle);
                b.vy=268*(float)sin(b.angle);
            }
            if(b==boss) ram(dt);
            if(b.kind==STAR) {
                double course=atan2(delta(ship.y-b.y,H),delta(ship.x-b.x,width))+.94*sin(b.life*3);
                b.vx+=(185*cos(course)-b.vx)*dt*3;
                b.vy+=(185*sin(course)-b.vy)*dt*3;
            }
            for(int j=0;j<i;j++) {
                Body other=rocks.get(j);
                if(other.entering || b==boss || other==boss) continue;
                if((b.kind==BOT && other.kind<STAR) || (other.kind==BOT && b.kind<STAR)) continue;
                collide(b,other);
            }
        }
        // Resolve after movement so either insertion order gives the same impact.
        for(int i=rocks.size()-1;i>=0;i--) {
            Body bot=rocks.get(i);
            if(bot.kind!=BOT) continue;
            for(Body rock:rocks) {
                if(rock.kind<STAR && distance(bot,rock)<=rock.r*.75f+bot.r*.8f) {
                    destroy(bot);
                    break;
                }
            }
        }
        quakes(dt);
        if(hull<=0) return;
        laser(dt);
        for(int i=shots.size()-1; i>=0; i--) {
            Body s = shots.get(i);
            if(s.kind==MISSILE) seek(s,dt);
            s.move(dt,width);
            for(int j=rocks.size()-1; j>=0; j--) {
                Body b = rocks.get(j);
                if(b.protection>0 || distance(b,s)>b.r*.75f+(s.kind==PLASMA?14:3)) continue;
                if(!b.entering) {
                    b.vx += s.vx*9/mass(b);
                    b.vy += s.vy*9/mass(b);
                }
                b.flash = .065f;
                burst(s,5,b.kind);
                int damage=s.kind==MISSILE?5:s.kind==PLASMA?4:1;
                b.hp-=b.r<30?min(2,damage):damage;
                if(b.hp<=0) destroy(b);
                s.life = 0;
                break;
            }
            if(s.life<=0) shots.remove(i);
        }
        if(grace<=0) for(Body b: rocks) {
            if(b==cargo || b.protection>0 || distance(b,ship)>b.r*(b==boss?.87f:.71f)+19) continue;
            if(power[2]>0) {
                if(b.kind==HUNTER || b==boss) {
                    b.hp-=6;
                    b.flash=.15f;
                    grace=.75f;
                    if(b.hp<=0) destroy(b);
                } else {
                    b.hp-=16;
                    b.flash=.13f;
                    grace=.45f;
                    if(b.hp<=0) destroy(b);
                }
                break;
            }
            hull=max(0,hull-(b==boss || b.kind==1?2:1));
            shake = 13;
            grace = 2.7f;
            comboTime = 0;
            ship.vx = b.vx*.6f+delta(ship.x-b.x,width)*4;
            ship.vy = b.vy*.6f+delta(ship.y-b.y,H)*4;
            if(hull==0) explode(ship,163);
            burst(ship,hull==0?160:70,0);
            sound(HIT,ship.x,.85f);
            break;
        }
        if(hull>0 && rocks.size()==(cargo==null?0:1)) {
            rocks.clear();
            wave();
        }
    }
}
