package fr.elotoha.caldera;

import java.util.ArrayList;
import java.util.Random;
import static java.lang.Math.*;

class Arena {
    static final float H = 600;
    static final int FIRE = 0, BREAK = 1, HIT = 2, BONUS = 3;
    static final String[] names = {"TRIDENT", "SURCHARGE", "BOUCLIER", "RÉPARATION"};
    final Random random = new Random();
    final ArrayList<Body> rocks = new ArrayList<>(), shots = new ArrayList<>(),
        sparks = new ArrayList<>(), items = new ArrayList<>();
    final Body ship = new Body();
    float width, thrustX, thrustY, cooldown, grace, shake, banner, comboTime;
    float[] power = new float[4];
    int hull, score, sector, kills, combo;
    boolean firing;

    static class Body {
        float x, y, vx, vy, r, angle, spin, life, flash;
        int kind, hp;
        void move(float dt, float width) {
            x = (x + vx*dt + width) % width;
            y = (y + vy*dt + H) % H;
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
        return (float)hypot(delta(a.x-b.x,width), delta(a.y-b.y,H));
    }

    void start() {
        ship.x = width/2;
        ship.y = H/2;
        ship.angle = -(float)PI/2;
        ship.vx = ship.vy = cooldown = comboTime = shake = 0;
        hull = 5;
        score = sector = kills = combo = 0;
        power = new float[4];
        shots.clear();
        rocks.clear();
        sparks.clear();
        items.clear();
        wave();
    }

    void wave() {
        sector++;
        grace = banner = 2;
        for (int i=0; i<min(10,sector+2); i++) {
            Body b = new Body();
            do {
                b.x = random.nextFloat()*width;
                b.y = random.nextFloat()*H;
            } while (distance(ship,b)<min(280,width*.36f));
            b.kind = (i+sector)%3;
            float speed = (52+min(125,sector*9)+random.nextFloat()*34)*(b.kind==1?1.32f:1);
            double aim = atan2(delta(ship.y-b.y,H),delta(ship.x-b.x,width)) + random.nextFloat()-.5;
            b.vx = speed*(float)cos(aim);
            b.vy = speed*(float)sin(aim);
            rock(b, 61+random.nextFloat()*18);
        }
    }

    void rock(Body b, float radius) {
        b.r = radius;
        b.hp = max(1, round(radius*radius*(b.kind==1?.0011f:b.kind==2?.0021f:.0016f)));
        b.angle = random.nextFloat()*6.28f;
        b.spin = (random.nextFloat()-.5f)*75/radius;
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

    void destroy(Body b) {
        rocks.remove(b);
        combo = comboTime>0 ? min(8,combo+1):1;
        comboTime = 2.4f;
        score += combo*round(b.r)*5;
        shake = max(shake,b.r*.085f);
        sound(BREAK,b.x,1.42f-b.r*.009f);
        burst(b,round(b.r),b.kind);
        if (++kills%5==1) {
            Body item = new Body();
            item.x = b.x;
            item.y = b.y;
            item.kind = (kills/5)%4;
            item.life = 11;
            items.add(item);
        }
        if (b.r<31) return;
        double direction = atan2(b.vy,b.vx)+PI/2+random.nextDouble()-.5;
        for(int side : new int[]{-1,1}) {
            Body child = new Body();
            float dx = side*(float)cos(direction), dy = side*(float)sin(direction);
            child.x = b.x+dx*b.r*.5f;
            child.y = b.y+dy*b.r*.5f;
            child.vx = b.vx+dx*104;
            child.vy = b.vy+dy*104;
            child.kind = b.kind;
            rock(child,b.r*.54f);
        }
    }

    void shoot(float angle) {
        Body b = new Body();
        float dx = (float)cos(angle), dy = (float)sin(angle);
        b.x = ship.x+20*dx;
        b.y = ship.y+20*dy;
        b.vx = ship.vx+dx*800;
        b.vy = ship.vy+dy*800;
        b.life = .88f;
        shots.add(b);
    }

    void update(float dt) {
        grace -= dt;
        banner -= dt;
        comboTime -= dt;
        cooldown -= dt;
        shake = max(0,shake-26*dt);
        for(int i=0; i<4; i++) power[i] -= dt;
        ship.vx += (thrustX*510-ship.vx*.245f)*dt;
        ship.vy += (thrustY*510-ship.vy*.245f)*dt;
        float limit = max(1,(float)hypot(ship.vx,ship.vy)/410);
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
        for(int i=sparks.size()-1; i>=0; i--) {
            Body p = sparks.get(i);
            p.move(dt,width);
            if(p.life<=0) sparks.remove(i);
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
                power[p.kind] = p.kind==3?1.6f:p.kind==2?4:9;
                if(p.kind==3) hull = min(5,hull+1);
                banner = -0.01f;
                sound(BONUS,p.x,1);
                burst(p,24,1);
                items.remove(i);
            } else if(p.life<=0) items.remove(i);
        }
        for(int i=0; i<rocks.size(); i++) {
            Body b = rocks.get(i);
            b.move(dt,width);
            for(int j=0; j<i; j++) collide(b,rocks.get(j));
        }
        for(int i=shots.size()-1; i>=0; i--) {
            Body s = shots.get(i);
            s.move(dt,width);
            for(int j=rocks.size()-1; j>=0; j--) {
                Body b = rocks.get(j);
                if(distance(b,s)>b.r*.9f+3) continue;
                b.vx += s.vx*9/mass(b);
                b.vy += s.vy*9/mass(b);
                b.flash = .065f;
                burst(s,5,b.kind);
                if(--b.hp<=0) destroy(b);
                s.life = 0;
                break;
            }
            if(s.life<=0) shots.remove(i);
        }
        if(grace<=0) for(Body b: rocks) {
            if(distance(b,ship)>b.r*.86f+14) continue;
            if(power[2]>0) {
                destroy(b);
                break;
            }
            hull--;
            shake = 13;
            grace = 2.1f;
            comboTime = 0;
            ship.vx = b.vx*.6f+delta(ship.x-b.x,width)*4;
            ship.vy = b.vy*.6f+delta(ship.y-b.y,H)*4;
            burst(ship,70,0);
            sound(HIT,ship.x,.85f);
            break;
        }
        if(rocks.isEmpty()) wave();
    }
}
