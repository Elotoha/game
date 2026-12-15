package fr.elotoha.caldera;

import java.util.ArrayList;
import java.util.Random;
import static java.lang.Math.*;

class Arena {
    static final float H = 600;
    static final int FIRE = 0, BREAK = 1, HIT = 2, ALARM = 3, VOICE = 4;
    static final String[] names = {"TRIDENT", "SURCHARGE", "BOUCLIER", "RÉPARATION", "MOTEUR", "PLASMA", "MISSILES"};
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
    static final int HUNTER=4;
    static final int CARGO=5;
    static final String[] hunters={"TRAQUEUR","VIPÈRE","VORTEX"};
    int variant;
    float cargoDelay;
    Body hunter, cargo;
    final ArrayList<Body> blasts=new ArrayList<>();
    float chargeTime, chargeAngle;
    int hunterHealth;
    static final int STAR=3, MOTOR=4, PLASMA=5, MISSILE=6;
    static final int[] rewards={MOTOR,0,2,PLASMA,1,MISSILE,3};
    static final String[] themes={"MAGMA","CRISTAL","BASALTE"};

    static class Body {
        float x, y, vx, vy, r, angle, spin, life, flash;
        int kind, hp;
        float protection;
        boolean entering;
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

    void start() {
        ship.x = width/2;
        ship.y = H/2;
        aim = ship.angle = -(float)PI/2;
        ship.vx = ship.vy = cooldown = comboTime = shake = 0;
        hull = 5;
        engine = drops = 0;

        missileDelay = rumbleDelay = 0;
        score = sector = kills = combo = 0;
        power = new float[names.length];
        shots.clear();
        rocks.clear();
        sparks.clear();
        blasts.clear();
        items.clear();
        wave();
    }

    void wave() {
        sector++;
        theme = (sector-1)%3;
        banner = 1.65f;
        cargo=null;
        cargoDelay=random.nextFloat()<.56f?10+random.nextFloat()*7:-1;
        hunter=null;
        variant=random.nextInt(hunters.length);
        remaining = max(30,44-sector*2);
        incoming = true;
        enemyDelay = sector%2==0?6:-1;
        shots.clear();
        sparks.clear();
        shake=0;
        sound(ALARM,width/2,1);
    }

    void arrive(int type) {
        boolean enemy=type==STAR || type==HUNTER;
        int count = enemy?1:sector<4?2:sector<9?3:4;
        int edge = random.nextInt(4);
        for(int i=0;i<count;i++) {
            Body b = new Body();
            float radius = type==HUNTER?51:enemy?31:99-random.nextFloat()*3;
            float offset = .25f+random.nextFloat()*.5f;
            int side = (edge+i)%4;
            b.x = side==0?-radius:side==2?width+radius:width*offset;
            b.y = side==1?-radius:side==3?H+radius:H*offset;
            b.entering = true;
            b.kind = enemy?type:i==1?2:i==2?1:0;
            float speed = enemy?163:(32+min(40,sector*4))*(b.kind==1?1.55f:1);
            double direction = atan2(H/2-b.y,width/2-b.x);
            b.vx = speed*(float)cos(direction);
            b.vy = speed*(float)sin(direction);
            rock(b,radius);
            if(type==HUNTER) {
                hunter=b;
                hunterHealth=32+min(12,sector);
                b.hp=hunterHealth;
                b.spin=2.2f;
                chargeTime=0;
            }
        }
    }

    void rock(Body b, float radius) {
        b.r = radius;
        int strength = radius>65?12:radius>35?6:3;
        b.hp = b.kind==STAR?9:b.kind==2?strength*3:strength;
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
        cargo.hp=5;
        cargo.vx=random.nextBoolean()?208:-208;
        cargo.x=cargo.vx>0?-cargo.r:width+cargo.r;
        cargo.y=120+random.nextFloat()*360;
        rocks.add(cargo);
    }

    void destroy(Body b) {
        explode(b,32+b.r*1.17f);
        rocks.remove(b);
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
        if(b==hunter) {
            hunter=null;
            return;
        }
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

    void shoot(float angle) {
        Body b = new Body();
        float dx = (float)cos(angle), dy = (float)sin(angle);
        b.x = ship.x+31*dx;
        b.y = ship.y+31*dy;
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
    void hunt(float dt) {
        float dx=delta(ship.x-hunter.x,width), dy=delta(ship.y-hunter.y,H);
        if(variant==1) {
            chargeTime=(chargeTime+dt)%3;
            double pursuit=atan2(dy,dx)+1.08*sin(5*chargeTime);
            float speed=chargeTime<2.25f?252:58;
            hunter.vx+=(speed*cos(pursuit)-hunter.vx)*dt*6;
            hunter.vy+=(speed*sin(pursuit)-hunter.vy)*dt*6;
            return;
        }
        if(variant==2) {
            chargeTime=(chargeTime+dt)%4;
            float d=max(1,(float)hypot(dx,dy));
            float speed=chargeTime<2?132:55;
            hunter.vx=speed*dx/d;
            hunter.vy=speed*dy/d;
            if(chargeTime>=2 && chargeTime<3.45f && d<280 && power[2]<=0) {
                ship.vx-=dt*190*dx/d;
                ship.vy-=dt*190*dy/d;
            }
            return;
        }
        float previous=chargeTime;
        chargeTime=(chargeTime+dt)%3.8f;
        if(chargeTime<1.6f) {
            double course=atan2(delta(ship.y-hunter.y,H),delta(ship.x-hunter.x,width));
            hunter.vx+=(142*cos(course)-hunter.vx)*dt*4;
            hunter.vy+=(142*sin(course)-hunter.vy)*dt*4;
        } else if(chargeTime<2.35f) {
            if(previous<1.6f)
                chargeAngle=(float)atan2(delta(ship.y-hunter.y,H),delta(ship.x-hunter.x,width));
            hunter.vx=hunter.vy=0;
        } else if(chargeTime<3.12f) {
            hunter.vx=470*(float)cos(chargeAngle);
            hunter.vy=470*(float)sin(chargeAngle);
        } else {
            hunter.vx*=1-6*dt;
            hunter.vy*=1-6*dt;
        }
    }

    void update(float dt) {
        effects(dt);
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
            grace=2;
        }
        if(remaining>0) {
            float before=remaining;
            remaining=max(0,remaining-dt);
            if(before>1.5f && remaining<=1.5f) sound(ALARM,width/2,.84f);
            if(remaining==0) arrive(HUNTER);
        }
        if(enemyDelay>0) {
            enemyDelay-=dt;
            if(enemyDelay<=0) {
                banner=1.5f;
                sound(ALARM,width/2,1.18f);
            }
        } else if(banner>0 && banner<=dt && sector%2==0) arrive(STAR);
        float rotation=(3.4f+engine*1.6f)*dt;
        float turn=delta(aim-ship.angle,(float)(PI*2));
        ship.angle+=max(-rotation,min(rotation,turn));
        float acceleration=225+engine*100;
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
        ship.vx += (thrustX*acceleration-ship.vx*.245f)*dt;
        ship.vy += (thrustY*acceleration-ship.vy*.245f)*dt;
        float limit = max(1,(float)hypot(ship.vx,ship.vy)/(204+engine*71));
        ship.vx /= limit;
        ship.vy /= limit;
        ship.move(dt,width);
        if (firing && cooldown<=0) {
            cooldown = power[1]>0?.069f:.139f;
            shoot(ship.angle);
            if(power[0]>0) {
                shoot(ship.angle-.21f);
                shoot(ship.angle+.21f);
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
            if(b==hunter) hunt(dt);
            if(b.kind==STAR) {
                double course=atan2(delta(ship.y-b.y,H),delta(ship.x-b.x,width))+.94*sin(b.life*3);
                b.vx+=(185*cos(course)-b.vx)*dt*3;
                b.vy+=(185*sin(course)-b.vy)*dt*3;
            }
            for(int j=0; j<i; j++) if(!rocks.get(j).entering) collide(b,rocks.get(j));
        }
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
            if(b==cargo || b.protection>0 || distance(b,ship)>b.r*.71f+19) continue;
            if(power[2]>0) {
                if(b==hunter) {
                    b.hp-=6;
                    b.flash=.15f;
                    grace=.75f;
                    if(b.hp<=0) destroy(b);
                } else destroy(b);
                break;
            }
            hull=max(0,hull-(b.kind==1?2:1));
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
