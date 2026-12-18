package fr.elotoha.caldera;

import java.util.ArrayList;
import java.util.Random;
import static java.lang.Math.*;

class Arena {
    static final float H = 600;
    static final int FIRE = 0, BREAK = 1, HIT = 2, ALARM = 3, VOICE = 4;
    static final int TEN=13, CRITICAL=14, WARNING=15, CLEAR=16, MASSIVE=17, MAXIMUM=18;
    static final int STONE=19, COLLAPSE=23, PASS=24, RAY=25, URGENCY=26, JET=27, PULSE_VOICE=28;
    static final String[] names = {"TRIDENT", "SURCHARGE", "BOUCLIER", "RÉPARATION", "MOTEUR", "PLASMA", "MISSILES", "LASER", "NOVA", "ONDE"};
    final Random random = new Random();
    final ArrayList<Body> rocks = new ArrayList<>(), shots = new ArrayList<>(),
        sparks = new ArrayList<>(), items = new ArrayList<>();
    final Body ship = new Body();
    final Body nova=new Body(), twin=new Body();
    final int[] upgrades=new int[names.length];
    float echo, portal;
    int tier(int kind) {
        if(kind<PLASMA || kind==PULSE) return 1;
        int base=kind==MISSILE && rapidMissiles?2:sector>=12?2:1;
        return min(3,max(base,upgrades[kind]));
    }

    void upgrade(int kind) {
        if(kind<PLASMA || kind==PULSE) return;
        upgrades[kind]=power[kind]>0?min(3,tier(kind)+1):0;
        if(tier(kind)==3) sound(MAXIMUM,width/2,1);
    }

    float orbit, novaDelay;
    float width, thrustX, thrustY, cooldown, grace, shake, banner, comboTime;
    float[] power = new float[names.length];
    int hull, score, sector, kills, combo;
    boolean firing, incoming;
    float aim, remaining, enemyDelay, missileDelay, rumbleDelay;
    int engine, theme, drops;
    static final int HUNTER=5, LASER=7, BOT=8;
    final ArrayList<Tremor> tremors=new ArrayList<>();
    float slow, prismTime;
    float pushX, pushY, beamLength, beamCharge, beamDamage, missTime;
    boolean beamLocked;
    Body beamTarget;
    int squad;
    final Kraken hydra=new Kraken();
    boolean kraken, duel, duelDone;
    boolean frost, titan, janus, broadsides;
    float launchDelay;
    static final int WARHEAD=9;
    static final float SEEK_TURN=(float)toRadians(68);
    boolean rapidMissiles, continuousFlame;
    static final int INTERCEPTOR=5, SCARAB=6;
    static final int NORMAL=0, GREY_FIELD=4, SWARM=7, DIAMOND_FIELD=8, GOLD_FIELD=9;
    int encounter;
    float laserCooldown;
    final Body blade=new Body();
    float bladeTime, bladeAngle;
    int platesLost;
    static final int[] salvage={Arena.MISSILE,2,3,Arena.LASER};
    String bossName() {
        return kraken?"KRAKEN":janus?"JANUS":titan?"TITAN":frost?"GLACIER":"COLOSSE";
    }

    boolean abyss() { return sector%30==6 || sector%30==24; }

    String sectorTitle() {
        if(abyss()) return "TROU NOIR";
        if(sector%5==0) return bossName();
        switch(encounter) {
            case STORM:return "TEMPÊTE";
            case GRAVITY_WELL:return "GRAVITÉ";
            case CONVOY:return "CONVOI ROYAL";
            case MINES:return "CHAMP DE MINES";
            case TIDE:return "MARÉE SISMIQUE";
            case SURVIVE:return "SURVIE   /   45 s";
            case TWINS:return "APOCALYPSE";
            case GOLIATH:return "DAVID ET GOLIATH";
        }
        if(encounter==GREY_FIELD) return "AVALANCHE";
        if(encounter==SWARM) return "ESSAIM";
        if(encounter==GOLD_FIELD) return "RUÉE VERS L’OR";
        return themes[theme];
    }

    static final int CARGO=6, BOSS=7, FLAME=7;
    static final String[] modules={"","CANONS LATÉRAUX","TOURELLE THERMIQUE"};
    final ArrayList<Body> debris=new ArrayList<>();
    final Body pulse=new Body();
    Body boss, wreck;
    int phase;
    float collapse, detached;
    final Body panel=new Body();
    int weapons, bossHealth, waveId;
    float flameAngle, burstLeft, ramTime, ramAngle, flameDelay, pulseDelay;
    static final String[] hunters={"TRAQUEUR","VIPÈRE","VORTEX","SISMIQUE","RUCHE","FAUCON","SCARABÉE"};
    int variant;
    float cargoDelay;
    Body cargo;
    final ArrayList<Body> blasts=new ArrayList<>();

    static final int DIAMOND=3, STAR=4, MOTOR=4, PLASMA=5, MISSILE=6, NOVA=8, PULSE=9, PRISM=10;
    static final float PULSE_DURATION=10, PULSE_PERIOD=4.2f;
    static final int[] rewards={MOTOR,LASER,2,NOVA,PLASMA,PULSE,1,MISSILE,3,0};
    static final String[] themes={"MAGMA","CRISTAL","BASALTE","DIAMANT"};

    static class Body {
        float x, y, vx, vy, r, angle, spin, life, flash;
        int kind, hp, maxHp, lastWave, texture;
        float protection, rage, burn, stun;
        boolean singularity, entering, guided, krakenHull, janusHull;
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

    void feedback(int duration) {}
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
        duelDone=duel=practice=warp.active=launch=false;
        exitTitle=recap=0;
        wreck=null;
        collapse=detached=0;
        drops=0;
        java.util.Arrays.fill(upgrades,0);
        portal=orbit=novaDelay=0;
        slow=prismTime=0;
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
        arcs.clear();
        items.clear();
        wave();
    }

    static final int STORM=11, GRAVITY_WELL=12, CONVOY=13, MINES=16, TIDE=21, SURVIVE=22, TWINS=23, GOLIATH=26;
    static final String[] ranks={"–","C","B","A","S","S+"};
    int sectorScore, peak, hits, completed, grade, timeBonus, cleanBonus, destroyedPoints;
    float recap, interval;
    int convoys;
    void award(int level,int rating) {}

    // The flight plane is z=0. Distances use the radius of the conduit.
    static class Passage {
        static final float WALL=.87f, HITBOX=.084f, SHOT=.031f;
        final ArrayList<Body> gates=new ArrayList<>(), bolts=new ArrayList<>();
        float x,y,vx,vy,time,delay,flash,hitX,hitY,hitZ,wall,success,travel;
        int rings,energy,points,chain;
        boolean active;

        static float path(float t) {return 3.1f*t+.028f*t*t;}
        static boolean aligned(Body o,float x,float y) {
            float r=o.r+(o.kind==0?0:HITBOX);
            return hypot(x-o.x,y-o.y)<=r;
        }
        void begin(int sector) {
            active=true;
            x=y=vx=vy=time=delay=flash=wall=success=travel=0;
            energy=5;
            points=rings=chain=0;
            gates.clear();
            bolts.clear();
            // The ring route is continuous. A rock guards a shortcut between
            // two rings, never the opening itself.
            for(int i=0;i<18;i++) {
                float t=1.86f+i*1.04f;
                double a=sector*.31+i*.91+sin(i*.67)*.68;
                float r=.39f+.17f*(float)abs(sin(i*.86));
                Body gate=new Body();
                gate.x=r*(float)cos(a);
                gate.y=r*(float)sin(a);
                gate.life=path(t);
                gate.r=i<4?.339f:.296f;
                gates.add(gate);
                if(i==17) break;
                Body obstacle=new Body();
                obstacle.kind=1;
                obstacle.life=path(t+.52f);
                obstacle.angle=(float)a;
                float drift=i%3==0?.33f:i%3==1?-.22f:.11f;
                obstacle.x=drift*(float)cos(a+.57);
                obstacle.y=drift*(float)sin(a+.57);
                obstacle.r=.17f+.011f*(i%4);
                gates.add(obstacle);
            }
        }
    }
    final Passage warp=new Passage();
    boolean launch,practice;
    float exitTitle;

    static int checkpointCount(int highest) {
        return 1+highest/10+(highest>1 && highest%10!=0?1:0);
    }
    static int checkpoint(int highest,int index) {
        return index==0?1:min(highest,index*10);
    }

    void train() { train(1); }
    void train(int level) {
        start(1);
        practice=true;
        warp.begin(level==1?5:level);
    }

    void loseSpeed() {
        if(warp.wall>0) return;
        warp.wall=.68f;
        warp.energy--;
        warp.chain=0;
        sound(HIT,width/2,.84f);
        feedback(60);
    }

    void travel(float dt) {
        Passage p=warp;
        p.time+=dt;
        p.flash-=dt;
        p.success-=dt;
        p.delay-=dt;
        p.wall-=dt;
        // A damped stick with additional braking on release avoids overshoot.
        float magnitude=(float)hypot(thrustX,thrustY);
        float speed=1.64f/max(1,magnitude);
        float k=1-(float)exp(-(magnitude<.1f?17:10)*dt);
        p.vx+=(thrustX*speed-p.vx)*k;
        p.vy+=(thrustY*speed-p.vy)*k;
        p.x+=dt*p.vx;
        p.y+=dt*p.vy;
        float dist=(float)hypot(p.x,p.y);
        if(dist>Passage.WALL) {
            p.x*=.84f/dist;
            p.y*=.84f/dist;
            p.vx=-p.x;
            p.vy=-p.y;
            loseSpeed();
        }
        if(firing && p.delay<=0) {
            Body bolt=new Body();
            bolt.x=p.x;
            bolt.y=p.y;
            p.bolts.add(bolt);
            sound(FIRE,width/2+p.x*220,1.26f);
            p.delay=.17f;
        }
        float advance=Passage.path(p.time)-p.travel;
        p.travel+=advance;
        p.hitZ-=advance;
        for(int i=p.bolts.size()-1;i>=0;i--) {
            Body bolt=p.bolts.get(i);
            bolt.life+=dt*10;
            if(bolt.life>11) p.bolts.remove(i);
        }
        // Resolve nearest first. Keep cleared gates visible behind the ship.
        for(int i=0;i<p.gates.size();i++) {
            Body o=p.gates.get(i);
            o.life-=advance;
            if(o.life< -1.65f) {p.gates.remove(i--);continue;}
            if(o.life+advance<=0) continue;
            if(o.kind==1) for(int j=0;j<p.bolts.size();j++) {
                Body bolt=p.bolts.get(j);
                float dz=o.life-bolt.life;
                if(dz>o.r+Passage.SHOT) break;
                if(hypot(hypot(o.x-bolt.x,o.y-bolt.y),dz)<o.r+Passage.SHOT+(assist?.055f:0)) {
                    p.bolts.remove(j);
                    p.hitX=o.x;
                    p.hitY=o.y;
                    p.hitZ=o.life;
                    p.flash=.32f;
                    p.points+=250;
                    sound(STONE,width/2+o.x*220,1.34f);
                    o.kind=-1;
                    break;
                }
            }
            if(o.kind<0) p.gates.remove(i--);
            else if(o.life<=0) {
                if(Passage.aligned(o,p.x,p.y)) {
                    if(o.kind==0) {
                        p.rings++;
                        p.success=.36f;
                        p.chain++;
                        p.points+=500+50*min(5,p.chain-1);
                        p.energy=min(5,p.energy+1);
                        sound(ALARM,width/2,1.61f);
                    } else loseSpeed();
                } else if(o.kind==0) p.chain=0;
            }
        }
        if(p.time>=20-.0005f || p.energy<=0) {
            p.active=false;
            if(practice) return;
            exitTitle=1.6f;
            if(p.energy>0) {
                score+=p.points;
                if(p.rings>=5) power[MISSILE]=6;
                if(p.rings>=9) { power[NOVA]=12; escort(0); }
                if(p.rings>=14) upgrades[NOVA]=3;
                if(p.rings>=17) hull=min(5,hull+1);
            } else sound(COLLAPSE,width/2,.87f);
            sectorScore=score;
            signal();
        }
    }

    void startDuel() {
        startChallenge(25);
    }
    void startChallenge(int level) {
        start(level);
        duel=true;
    }

    void finishSector() {
        completed=sector;
        launch=sector%5==0;
        destroyedPoints=score-sectorScore;
        timeBonus=round(remaining*100);
        cleanBonus=hits==0?5000:0;
        grade=remaining<=0 && encounter!=SURVIVE?1:hits>1?2:hits==1?3:peak>=4?5:4;
        score+=timeBonus+cleanBonus;
        if(!duel) award(completed,grade);
        recap=2.65f;
        sound(CLEAR,width/2,1);
        wave();
    }

    void signal() {
        sound(ALARM,width/2,1);
        if(sector%5==0) sound(WARNING,width/2,1);
        if(encounter==DIAMOND_FIELD || encounter==GOLIATH) sound(MASSIVE,width/2,1);
    }

    void swarm(int n) {
        for(int i=0;i<n;i++) {
            Body b=new Body();
            boolean top=i%2==0;
            b.x=width*(.12f+.76f*(i+.5f)/n);
            b.y=top?-26:H+26;
            b.entering=true;
            b.vy=(top?1:-1)*(150+random.nextFloat()*90);
            b.vx=random.nextFloat()*64-32;
            rock(b,24);
        }
    }

    void special() {
        switch(encounter) {
            case STORM: swarm(22); break;
            case GOLIATH:
                arrive(0);
                swarm(8);
                break;
            case GRAVITY_WELL:
                arriveHunter(2);
                arriveHunter(2);
                for(int j=0;j<2;j++) {
                    Body vortex=rocks.get(j);
                    vortex.x=j==0?-55:width+55;
                    vortex.y=H/2;
                    vortex.vx=j==0?153:-153;
                    vortex.vy=0;
                }
                swarm(6);
                break;
            case CONVOY:
                transport();
                convoys=2;
                arriveHunter(1);
                arriveHunter(INTERCEPTOR);
                break;
            case MINES:
                for(int j=0;j<3;j++) {
                    int start=rocks.size();
                    arrive(STAR);
                    for(int i=start;i<rocks.size();i++) {
                        Body mine=rocks.get(i);
                        mine.x=width*(.125f+.25f*(i-start));
                        mine.y=j==2?H+45:-45-j*215;
                        mine.vx=0;
                        mine.vy=j==2?-138:138;
                        mine.timer=1;
                        mine.chargeAngle=110+j*190;
                    }
                }
                break;
            case TIDE:
                arriveHunter(3); arriveHunter(3);
                arrive(0);
                break;
            case SURVIVE:
                interval=5;
                arrive(STAR);
                break;
            case TWINS:
                arriveHunter(0);
                arriveHunter(3);
                for(Body twin:rocks) {
                    twin.r=104;
                    twin.hp=twin.maxHp=245;
                    twin.texture=7;
                }
                power[MISSILE]=9;
                break;
        }
    }

    void wave() {
        sector++;
        weapons=min(2,sector-1);
        boss=null;
        phase=1;
        ramTime=flameDelay=burstLeft=pulse.r=0;
        echo=0;
        theme = (sector-1)%3;
        banner = 1.65f;
        cargo=null;
        cargoDelay=random.nextFloat()<.56f?10+random.nextFloat()*7:-1;
        stopBeam(false);
        tremors.clear();
        titan=sector%15==0;
        janus=sector%30==20;
        kraken=sector%30==25;
        frost=!titan && !janus && !kraken && sector%10==0;
        launchDelay=1.65f;
        broadsides=false;
        bladeTime=0;
        platesLost=0;
        rapidMissiles=sector>=6;
        continuousFlame=sector>=8;
        encounter=sector%10;
        if(encounter!=GREY_FIELD && encounter!=SWARM && encounter!=DIAMOND_FIELD && encounter!=GOLD_FIELD) encounter=NORMAL;
        switch(sector%30) {
            case STORM: case GRAVITY_WELL: case CONVOY: case MINES:
            case TIDE: case SURVIVE: case TWINS: case GOLIATH: encounter=sector%30;
        }
        if(encounter==DIAMOND_FIELD || encounter==GOLIATH) theme=DIAMOND;
        sectorScore=score;
        peak=hits=convoys=0;
        variant=random.nextInt(hunters.length);
        squad=sector%2==0 && sector%5!=0?STAR:HUNTER;
        remaining = max(30,44-sector*2);
        incoming = true;
        enemyDelay=sector>=2 && sector!=5?6:-1;
        if(sector%5==0) remaining=titan || janus || kraken?59:48;
        if(encounter!=NORMAL || titan || janus || kraken) {
            enemyDelay=-1;
            cargoDelay=-1;
            if(!titan && !janus && !kraken) remaining=(encounter==GOLD_FIELD || encounter==DIAMOND_FIELD)?59:encounter==GREY_FIELD?39:30;
        }
        shots.clear();
        sparks.clear();
        shake=0;
        if(encounter==SURVIVE || encounter==CONVOY) remaining=45;
        if(encounter==GOLIATH || encounter==TWINS || encounter==TIDE) remaining=59;
        if(abyss()) remaining=49;
        if(recap<=0) signal();
    }

    void arriveHunter(int style) {
        int saved=variant;
        variant=style;
        arrive(HUNTER);
        variant=saved;
    }

    void arrive(int type) {
        boolean enemy=type>=STAR;
        int count=enemy || sector%5==0?1:sector<4?2:3;
        if(type==STAR && sector>=4) count=sector>=8?4:3;
        if(!enemy && encounter==GREY_FIELD) count=5;
        if(!enemy && (encounter==DIAMOND_FIELD || encounter==GOLIATH)) count=1;
        int edge = random.nextInt(4);
        for(int i=0;i<count;i++) {
            Body b = new Body();
            float radius = type==BOSS?136:type==HUNTER?51:enemy?34:99-random.nextFloat()*3;
            if(type==BOSS && titan) radius=178;
            if(type==BOSS && kraken) radius=80;
            if(type==BOSS && janus) radius=145;
            float offset = .25f+random.nextFloat()*.5f;
            int side = (edge+i)%4;
            b.x = side==0?-radius:side==2?width+radius:width*offset;
            b.y = side==1?-radius:side==3?H+radius:H*offset;
            if(type==STAR && count>1) {
                float slot=i-(count-1)*.5f;
                b.x=width/2+slot*104;
                b.y=-radius-slot*slot*22;
            }
            if(!enemy && encounter==GREY_FIELD) {
                b.x=(i%2==0?.23f+.27f*(i/2):.35f+.3f*(i/2))*width;
                b.y=i%2==0?-radius:H+radius;
            }
            b.entering = true;
            b.kind = enemy?type:min(i,min(2,sector-1));
            if(!enemy && sector==3 && i==1) b.kind=2;
            if(!enemy && encounter==GREY_FIELD) b.kind=0;
            if(!enemy && encounter==GOLD_FIELD) b.kind=2;
            if(!enemy && (encounter==DIAMOND_FIELD || encounter==GOLIATH)) b.kind=DIAMOND;
            if(!enemy && encounter==TIDE) b.kind=2;
            if(!enemy && abyss() && i==0) b.singularity=true;
            float speed = b.singularity?45:enemy?163:(32+min(40,sector*4))*(b.kind==1?1.55f:1);
            double direction = atan2(H/2-b.y,width/2-b.x);
            b.vx = speed*(float)cos(direction);
            b.vy = speed*(float)sin(direction);
            rock(b,radius);
            if(type==BOSS) {
                boss=b;
                bossHealth=kraken?300:janus?480:titan?570:385+min(220,sector*6);
                b.hp=b.maxHp=bossHealth;
                if(kraken) {
                    b.krakenHull=true;
                    b.angle=(float)direction;
                    b.spin=0;
                    hydra.reset(this);
                } else if(janus) {
                    b.janusHull=true;
                    b.angle=(float)(direction+PI/2);
                    b.spin=0;
                } else b.spin=.65f;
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
        int hardness=b.singularity?2:b.kind==DIAMOND?16:b.kind==2?4:b.kind==1?2:1;
        b.hp = b.kind==STAR?14:strength*hardness;
        b.maxHp=b.hp;
        b.angle = random.nextFloat()*6.28f;
        b.spin = b.kind==STAR?4:(random.nextBoolean()?1:-1)*(45+random.nextFloat()*30)/radius;
        rocks.add(b);
    }

    float mass(Body b) {
        return b.r*b.r*(b.kind==1?.65f:b.kind==2?3.8f:b.kind==DIAMOND?1.45f:1);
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
        blast.kind=source.kind;
        blast.angle=source.angle;
        blast.life=1;
        blasts.add(blast);
    }

    void effects(float dt) {
        portal-=dt;
        if(detached>0) {
            detached-=dt;
            panel.move(dt,width);
        }
        if(wreck!=null) {
            int before=(int)(collapse*6);
            collapse=max(0,collapse-dt);
            wreck.angle+=dt*1.7f;
            if(collapse==0) {
                explode(wreck,245);
                burst(wreck,116,2);
                shake=14;
                feedback(130);
                sound(COLLAPSE,wreck.x,.83f);
                wreck=null;
            } else if((int)(collapse*6)!=before) {
                Body spark=new Body();
                spark.x=wreck.x+89*(float)sin(before*51);
                spark.y=wreck.y+89*(float)cos(before*51);
                explode(spark,56+before%3*15);
                burst(spark,22,0);
            }
        }
        for(int i=arcs.size()-1;i>=0;i--) if((arcs.get(i).life-=dt)<=0) arcs.remove(i);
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
        if(b==boss || b.kind==DIAMOND && b.r>65) slow=.31f;
        explode(b,32+b.r*1.17f);
        rocks.remove(b);
        if(b==beamTarget) stopBeam(true);
        if(b.kind==WARHEAD) {
            burst(b,24,0);
            if(rumbleDelay<=0) {
                sound(BREAK,b.x,1.08f);
                rumbleDelay=.19f;
            }
            return;
        }
        if(b.parent!=null) {
            b.parent.drone=null;
            b.parent.timer=1.4f;
        }
        if(b.kind<STAR) {
            for(int i=0;i<(b.kind==DIAMOND?32:8);i++) {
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
                if(i<8) {
                    chip.variant=i+1;
                    chip.r=b.r;
                }
                chip.angle=i<8?b.angle:(float)angle;
                chip.spin=(i<8?1.5f:8)+random.nextFloat()*(i<8?2:9);
                chip.life=.35f+random.nextFloat()*.34f;
                debris.add(chip);
            }
        }
        combo = comboTime>0 ? min(8,combo+1):1;
        peak=max(peak,combo);
        comboTime = 2.4f;
        score += combo*round(b.r)*5;
        shake = max(shake,b.r*.085f);
        if(b.r>65) feedback(b==boss?145:58);
        if(rumbleDelay<=0 || b.r>65) {
            sound(b==boss?COLLAPSE:b.kind<STAR?STONE+b.kind:BREAK,b.x,1.04f-b.r*.002f);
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
        if (++kills%3==1 || b.kind==STAR || b==boss) {
            Body item = new Body();
            item.x = b.x;
            item.y = b.y;
            item.kind = b==boss?NOVA:rewards[drops++%rewards.length];
            if(item.kind==MOTOR && engine==3) item.kind=MISSILE;
            item.life = 11;
            items.add(item);
        }
        if(b==boss) {
            wreck=b;
            collapse=2.15f;
            boss=null;
            score+=5000;
            hull=min(5,hull+1);
            return;
        }
        if(b.kind==HUNTER) {
            if(b.variant==SCARAB && b.r>35) {
                for(int sign=-1;sign<=1;sign+=2) {
                    Body half=new Body();
                    half.x=b.x+sign*25;
                    half.y=b.y;
                    half.kind=HUNTER;
                    half.variant=SCARAB;
                    half.r=26;
                    half.hp=half.maxHp=12;
                    half.vx=sign*155;
                    half.protection=.35f;
                    rocks.add(half);
                }
            }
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
            child.singularity=b.singularity;
            child.protection = .58f;
            rock(child,b.r*(b.kind==0?.48f+random.nextFloat()*.13f:.54f));
        }
    }

    int shotDamage(Body s) {
        if(s.kind==NOVA && tier(NOVA)==1) return 2;
        return s.kind==MISSILE?3:s.kind==PLASMA?2:s.kind==PRISM?4:1;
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

    void escort(float dt) {
        orbit+=dt*1.95f;
        novaDelay-=dt;
        companion(nova,orbit);
        if(tier(NOVA)==3) companion(twin,orbit+(float)PI);
        if(novaDelay<=0 && !incoming) novaDelay=tier(NOVA)==3?.48f:tier(NOVA)==2?.29f:.30f;
    }

    void companion(Body n,float phase) {
        float radius=76+12*(float)sin(phase*2.5);
        n.x=(ship.x+radius*(float)cos(phase)+width)%width;
        n.y=(ship.y+radius*(float)sin(phase)+H)%H;
        if(incoming) return;
        Body target=null;
        float best=390;
        for(Body b:rocks) {
            if(b==cargo || b.entering || b.protection>0) continue;
            float risk=distance(ship,b)-b.r;
            if(risk<best) {
                best=risk;
                target=b;
            }
        }
        n.flash=best<170?1:0;
        if(target==null) { n.angle=ship.angle; return; }
        float dx=delta(target.x-ship.x,width), dy=delta(target.y-ship.y,H);
        float d=max(1,(float)hypot(dx,dy));
        if(best<135 && n==nova) {
            n.x=(ship.x+45*dx/d+width)%width;
            n.y=(ship.y+45*dy/d+H)%H;
        } else if(distance(target,n)<target.r+24) {
            n.x=(ship.x-67*dx/d+width)%width;
            n.y=(ship.y-67*dy/d+H)%H;
        }
        float speed=680;
        float lead=max(0,distance(n,target)-target.r*.75f)/speed;
        dx=delta(target.x-n.x,width)+target.vx*lead;
        dy=delta(target.y-n.y,H)+target.vy*lead;
        n.angle=(float)atan2(dy,dx);
        if(novaDelay>0) return;
        int offset=tier(NOVA)>=2?8:0;
        for(int i=-offset;i<=offset;i+=16) {
            Body bolt=new Body();
            bolt.kind=NOVA;
            bolt.x=n.x-i*(float)sin(n.angle);
            bolt.y=n.y+i*(float)cos(n.angle);
            bolt.vx=speed*(float)cos(n.angle);
            bolt.vy=speed*(float)sin(n.angle);
            bolt.life=.8f;
            shots.add(bolt);
        }
    }

    void arc(Body from,int damage,int jumps) {
        Body previous=null;
        for(int i=0;i<jumps;i++) {
            Body target=null;
            float best=225;
            for(Body b:rocks) {
                if(b==boss && kraken && hydra.guard!=null) continue;
                if(b==from || b==previous || b.hp<=0 || b.protection>0 || b.entering) continue;
                float gap=(float)hypot(from.x-b.x,from.y-b.y);
                if(gap<best) { best=gap; target=b; }
            }
            if(target==null) return;
            Body link=new Body();
            link.x=from.x; link.y=from.y;
            link.vx=target.x; link.vy=target.y;
            link.life=.14f;
            arcs.add(link);
            target.hp-=damage;
            target.flash=.12f;
            if(target.hp<=0) destroy(target);
            previous=from;
            from=target;
        }
    }
    final ArrayList<Body> arcs=new ArrayList<>();

    float sensitivity=1;
    boolean assist;
    // Softened radial acceleration, with a finite range and no velocity jump at the edge.
    void attract(Body source,Body target,float strength,float dt) {
        float x=source.x-target.x,y=source.y-target.y;
        if(!source.entering && !target.entering) {
            x=delta(x,width);
            y=delta(y,H);
        }
        float d=(float)hypot(x,y),range=90+source.r*3.25f;
        if(d>=range || d<.001f) return;
        float falloff=1-d/range;
        float a=strength*source.r*source.r*.060f*falloff*falloff*dt/d;
        target.vx+=x*a;
        target.vy+=y*a;
    }

    void gravity(float dt) {
        for(int i=0;i<rocks.size();i++) {
            Body well=rocks.get(i);
            if(!well.singularity || well.protection>0) continue;
            attract(well,ship,1,dt);
            for(int j=0;j<rocks.size();j++) {
                Body b=rocks.get(j);
                if(b!=well && b.kind<STAR && !b.entering && b.protection<=0)
                    attract(well,b,min(1,38/b.r),dt);
            }
            for(int j=0;j<shots.size();j++) attract(well,shots.get(j),1.45f,dt);
        }
    }

    void pilot(float dt) {
        float rotation=(3.4f+engine*1.6f)*dt*sensitivity;
        float adjusted=aim;
        if(assist && firing) {
            float best=.13f;
            for(Body rock:rocks) {
                if(rock.protection>0 || rock.entering) continue;
                float angle=(float)atan2(rock.y-ship.y,rock.x-ship.x);
                float diff=delta(angle-aim,(float)(2*PI));
                if(abs(diff)<best) {
                    adjusted=aim+.68f*diff;
                    best=abs(diff);
                }
            }
        }
        float turn=delta(adjusted-ship.angle,(float)(PI*2));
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
            // Integrate a radial field over the time spent inside the moving cloud.
            float dx=delta(ship.x-orb.x,width), dy=delta(ship.y-orb.y,H);
            float d=(float)hypot(dx,dy);
            if(d<orb.r && power[2]<=0) {
                float acceleration=1650*strength*(1-d/orb.r);
                if(d<.001f) {
                    dx=orb.vx;
                    dy=orb.vy;
                    d=max(1,(float)hypot(dx,dy));
                }
                pushX+=dx/d*acceleration*dt;
                pushY+=dy/d*acceleration*dt;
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
        laserCooldown=lock?.5f:0;
    }

    void laser(float dt) {
        if(!firing || power[LASER]<=0) {
            stopBeam(false);
            return;
        }
        if(beamLocked) {
            laserCooldown-=dt;
            if(laserCooldown>.00001f) return;
            stopBeam(false);
        }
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
        if(kraken && boss!=null) {
            for(Kraken.Arm a:hydra.arms) if(a.hp>0) for(Body p:a.joints) {
                float x=p.x-ship.x,y=p.y-ship.y;
                // The beam ends at the screen edge. Test visible wrapped joints too.
                if(!p.entering) {
                    x=(p.x+width)%width-ship.x;
                    y=(p.y+H)%H-ship.y;
                }
                float along=x*dx+y*dy,cross=x*dy-y*dx;
                if(along<=0 || abs(cross)>p.r) continue;
                float contact=max(32,along-(float)sqrt(max(0,p.r*p.r-cross*cross)));
                if(contact<length) {length=contact;closest=a;}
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
        beamCharge=min(1,beamCharge+dt/(tier(LASER)>=2?1.06f:1.65f));
        if(closest.kind==DIAMOND && prismTime<=0 && beamCharge>.25f) {
            prismTime=.48f;
            for(int side=-1;side<=1;side+=2) {
                Body shard=new Body();
                shard.kind=PRISM;
                shard.parent=closest;
                shard.x=closest.x;
                shard.y=closest.y;
                float angle=ship.angle+side*.77f;
                shard.vx=680*(float)cos(angle);
                shard.vy=680*(float)sin(angle);
                shard.life=.38f;
                shots.add(shard);
            }
        }
        beamDamage+=dt*(2+55*beamCharge*beamCharge);
        if(beamDamage>=1) {
            if(closest instanceof Kraken.Arm) {
                int damage=(int)beamDamage;
                beamDamage-=damage;
                hydra.damage(this,(Kraken.Arm)closest,damage);
                return;
            }
            if(tier(LASER)==3 && closest.timer<=0 && closest.kind<STAR) {arc(closest,2,2);closest.timer=.24f;}
            boolean core=closest==boss && phase==3 &&
                abs((closest.x-ship.x)*dy-(closest.y-ship.y)*dx)<36;
            closest.hp-=(int)beamDamage*(core?2:1);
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
        if(hunter.variant==INTERCEPTOR) {
            hunter.timer-=dt;
            if(hunter.timer<=0) {
                float angle=(float)atan2(dy+ship.vy*.5f,dx+ship.vx*.5f);
                hunter.angle=angle+(float)PI/2;
                hunter.vx=330*(float)cos(angle);
                hunter.vy=330*(float)sin(angle);
                hunter.timer=1.85f;
            } else if(hunter.timer<.85f) {
                hunter.vx*=1-4*dt;
                hunter.vy*=1-4*dt;
            }
            hunter.spin=0;
            return;
        }
        if(hunter.variant==SCARAB) {
            double course=atan2(dy,dx);
            float speed=hunter.r>35?96:220;
            hunter.spin=0;
            hunter.angle=(float)course-(float)PI/2;
            hunter.vx+=(speed*cos(course)-hunter.vx)*dt*3;
            hunter.vy+=(speed*sin(course)-hunter.vy)*dt*3;
            return;
        }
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

    void titanAttack(float dt) {
        float dx=delta(ship.x-boss.x,width), dy=delta(ship.y-boss.y,H);
        float d=max(1,(float)hypot(dx,dy));
        boss.vx=(50+phase*6)*dx/d;
        boss.vy=(50+phase*6)*dy/d;
        if(platesLost<salvage.length && boss.hp<=bossHealth*(.85f-platesLost*.2f)) {
            Body item=new Body();
            item.kind=salvage[platesLost++];
            item.x=(boss.x+dx*.7f+width)%width;
            item.y=(boss.y+dy*.7f+H)%H;
            item.life=12;
            items.add(item);
            burst(item,16,2);
        }
        bladeTime=(bladeTime+dt)%5;
        if(bladeTime<2) bladeAngle=(float)atan2(dy,dx);
        // Telegraph, throw and reel the plate back into its socket.
        float travel=max(0,min(1,(bladeTime-2.8f)/1.9f));
        float extension=365*(float)sin(PI*travel);
        blade.x=(boss.x+(138+extension)*(float)cos(bladeAngle)+width)%width;
        blade.y=(boss.y+(138+extension)*(float)sin(bladeAngle)+H)%H;
        blade.angle=bladeAngle+(float)PI/2;
        blade.r=60;
        blade.vx=boss.vx;
        blade.vy=boss.vy;
    }

    // Janus tracks the player's nearest image across the wrapping arena.
    void huntJanus(float dt) {
        float dx=delta(ship.x-boss.x,width), dy=delta(ship.y-boss.y,H);
        float heading=(float)atan2(dy,dx);
        float speed=85+14*phase;
        boss.angle=heading+(float)PI/2;
        boss.vx=speed*(float)cos(heading);
        boss.vy=speed*(float)sin(heading);
        float before=launchDelay;
        launchDelay-=dt;
        if(before>.85f && launchDelay<=.85f) sound(ALARM,boss.x,broadsides?1.26f:.83f);
        if(launchDelay>0) return;
        if(broadsides) {
            launchWarhead(heading-(float)PI/2,true);
            launchWarhead(heading+(float)PI/2,true);
        } else {
            launchWarhead(heading+(float)PI,false);
        }
        sound(JET,boss.x,.63f);
        broadsides=phase==3 && !broadsides;
        launchDelay=phase==1?4.7f:phase==2?3.9f:3.1f;
    }

    void launchWarhead(float angle,boolean seeker) {
        Body m=new Body();
        m.kind=WARHEAD;
        m.guided=seeker;
        m.r=seeker?22:34;
        m.hp=m.maxHp=seeker?6:12;
        m.angle=angle;
        float dx=(float)cos(angle), dy=(float)sin(angle);
        m.x=(boss.x+dx*(boss.r+m.r)+width)%width;
        m.y=(boss.y+dy*(boss.r+m.r)+H)%H;
        float speed=seeker?92:208;
        m.vx=dx*speed;
        m.vy=dy*speed;
        m.timer=seeker?1:0;
        m.life=seeker?7.5f:(float)hypot(width,H)/speed;
        rocks.add(m);
    }

    void guideWarhead(Body m,float dt) {
        float steering=max(0,dt-m.timer);
        m.timer=max(0,m.timer-dt);
        if(!m.guided || steering<=.00001f) return;
        float desired=(float)atan2(delta(ship.y-m.y,H),delta(ship.x-m.x,width));
        float turn=delta(desired-m.angle,(float)(2*PI));
        float limit=SEEK_TURN*steering;
        m.angle+=max(-limit,min(limit,turn));
        float speed=min(150,(float)hypot(m.vx,m.vy)+72*steering);
        m.vx=speed*(float)cos(m.angle);
        m.vy=speed*(float)sin(m.angle);
    }

    void clearWarheads() {
        for(int i=rocks.size()-1;i>=0;i--) {
            Body m=rocks.get(i);
            if(m.kind==WARHEAD && (boss==null || m.life<=0)) destroy(m);
        }
    }

    void ram(float dt) {
        int stage=boss.hp<=bossHealth*.35f?3:boss.hp<=bossHealth*.70f?2:1;
        if(kraken) {
            if(stage>phase) sound(ALARM,boss.x,1.2f);
            phase=stage;
            hydra.step(this,dt);
            return;
        }
        if(stage>phase) {
            phase=stage;
            detached=1.1f;
            panel.x=boss.x;
            panel.y=boss.y;
            panel.vx=phase==2?220:-220;
            panel.vy=-97;
            panel.spin=4;
            panel.r=54;
            explode(boss,84);
            burst(boss,48,2);
            if(!janus || phase!=3) sound(ALARM,boss.x,1.2f);
            if(janus && phase==3) {
                broadsides=true;
                launchDelay=.95f;
            } else if(!janus) boss.timer=.92f;
        }
        if(janus) {
            huntJanus(dt);
            return;
        }
        if(phase>=2 && boss.timer>0 && (boss.timer-=dt)<=0) {
            Body drone=new Body();
            drone.kind=BOT;
            drone.hp=6;
            drone.r=19;
            drone.x=boss.x;
            drone.y=boss.y;
            drone.protection=.24f;
            rocks.add(drone);
            burst(drone,12,1);
        }
        dt*=1+.13f*(phase-1);
        if(titan) {
            titanAttack(dt);
            return;
        }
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
            if(burstLeft>0 && !continuousFlame) flameDelay=1.7f;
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
        if(continuousFlame || burstLeft==0) burstLeft=.34f;
        flameDelay=burstLeft>.08f?(continuousFlame?.105f:.09f):1.7f;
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
        if(power[PULSE]<=0) {
            pulse.r=echo=pulseDelay=0;
            return;
        }
        pulseDelay-=dt;
        if(echo>0 && (echo-=dt)<=0) {
            pulse.r=1;
            waveId++;
            sound(BREAK,ship.x,1.67f);
        }
        if(pulseDelay<=0) {
            pulseDelay=PULSE_PERIOD;
            if(sector>=11) echo=.57f;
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
            if(b==boss && kraken && hydra.guard!=null) continue;
            if(b.lastWave==waveId || b.protection>0 || d>pulse.r+b.r*.75f) continue;
            b.lastWave=waveId;
            if(sector>=16 && (b.kind==HUNTER || b.kind==STAR)) b.stun=.45f;
            boolean massive=b.kind<STAR && b.r>65;
            b.flash=massive?.035f:.1f;
            if(!b.entering && b.kind<STAR) {
                float push=min(180,5800/b.r)/max(1,d);
                if(massive) push*=.05f;
                b.vx+=delta(b.x-pulse.x,width)*push;
                b.vy+=delta(b.y-pulse.y,H)*push;
                if(!massive) b.spin*=-1;
            }
            b.hp-=massive?1:sector>=11?2:4;
            if(b.hp<=0) destroy(b);
        }
        if(pulse.r>=300) pulse.r=0;
    }

    void impact(Body b) {
        if(power[NOVA]>0 && hull==1) {
            power[NOVA]=0;
            portal=.5f;
            explode(nova,64);
            grace=2;
            sound(BREAK,nova.x,1.12f);
            return;
        }
        hits++;
        hull=max(0,hull-(b==boss || b.kind==1 || (b.kind==WARHEAD && !b.guided)?2:1));
        shake = 13;
        grace = 2.7f;
        comboTime = 0;
        ship.vx = b.vx*.6f+delta(ship.x-b.x,width)*4;
        ship.vy = b.vy*.6f+delta(ship.y-b.y,H)*4;
        if(hull==0) explode(ship,163);
        burst(ship,hull==0?160:70,0);
        feedback(95);
        if(hull==1) sound(CRITICAL,ship.x,1);
        sound(HIT,ship.x,.85f);
    }

    void update(float dt) {
        if(warp.active) {travel(dt);return;}
        if(practice || duelDone) return;
        exitTitle-=dt;
        effects(dt);
        prismTime-=dt;
        gravity(dt);
        pilot(dt);
        if(power[NOVA]>0) escort(dt);
        rumbleDelay-=dt;
        missileDelay-=dt;
        if(recap>0) {
            shake=max(0,shake-26*dt);
            recap-=dt;
            if(recap<=0) {
                if(duel) { duelDone=true; launch=false; return; }
                if(launch) {
                    warp.begin(completed);
                    launch=false;
                } else signal();
            }
            return;
        }
        if(incoming) {
            if(banner>dt) {
                banner-=dt;
                return;
            }
            incoming=false;
            banner=0;
            if(encounter==DIAMOND_FIELD || encounter==GOLIATH) {
                power[MISSILE]=9;
                power[NOVA]=20;
                power[PLASMA]=9;
                power[LASER]=0;
                escort(0);
            }
            if(encounter>=STORM) special();
            else if(encounter==SWARM) {
                arrive(STAR);
                arriveHunter(INTERCEPTOR);
                arriveHunter(SCARAB);
                arriveHunter(3);
            } else if(!titan && !janus && !kraken) arrive(0);
            if(sector%5==0) arrive(BOSS);
            if(sector==10) power[MISSILE]=8;
            grace=2;
        }
        if(encounter==CONVOY && cargo==null && cargoDelay<=0 && convoys>0) {
            cargoDelay=2;
            convoys--;
        }
        if(encounter==SURVIVE) {
            if(remaining<=dt) {
                remaining=0;
                rocks.clear();
                finishSector();
                return;
            }
            interval-=dt;
            if(interval<=1.5f && interval+dt>1.5f) sound(ALARM,width/2,1);
            if(interval<=0) {
                interval=remaining<24?2.8f:4;
                if(remaining<24 && rocks.size()<9) arriveHunter(INTERCEPTOR);
                if(remaining<14 && rocks.size()<10) arriveHunter(2);
                if(rocks.size()<12) arriveHunter(random.nextInt(hunters.length));
                if(rocks.size()<6) arrive(STAR);
            }
        }
        if(remaining>0) {
            float before=remaining;
            remaining=max(0,remaining-dt);
            if(before>10 && remaining<=10) sound(TEN,width/2,1);
            if(encounter!=SURVIVE && before>1.5f && remaining<=1.5f) sound(ALARM,width/2,.84f);
            if(remaining==0) {
                arrive(HUNTER);
                if(sector>=8) arriveHunter((variant+1)%hunters.length);
            }
        }
        if(enemyDelay>0) {
            enemyDelay-=dt;
            if(enemyDelay<=0) {
                banner=1.5f;
                sound(ALARM,width/2,1.18f);
            }
        } else if(banner>0 && banner<=dt) {
            if(squad==STAR) arrive(STAR);
            else arriveHunter(sector%4==3?3:4);
        }
        if(firing && power[MISSILE]>0 && missileDelay<=0) {
            int spread=tier(MISSILE)==3?1:0;
            for(int j=-spread;j<=spread;j++) {
                Body missile=new Body();
                missile.x=ship.x;
                missile.y=ship.y;
                missile.kind=MISSILE;
                missile.angle=ship.angle+j*.62f;
                missile.life=2.6f;
                shots.add(missile);
            }
            sound(JET,ship.x,1);
            feedback(9);
            missileDelay=spread>0?.69f:tier(MISSILE)>=2?.34f:.58f;
        }
        grace -= dt;
        banner -= dt;
        comboTime -= dt;
        cooldown -= dt;
        shake = max(0,shake-26*dt);
        if(power[NOVA]>0 && power[NOVA]<=dt) portal=.5f;
        for(int i=0; i<power.length; i++) power[i] -= dt;
        automaticWeapons(dt);
        if (firing && power[LASER]<=0 && cooldown<=0) {
            cooldown = power[1]>0?.135f:.20f;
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
            if(power[NOVA]>0 && (distance(nova,p)<84 || tier(NOVA)==3 && distance(twin,p)<84)) p.parent=nova;
            if(d<112 || p.parent==nova) {
                p.vx = delta(ship.x-p.x,width)*5;
                p.vy = delta(ship.y-p.y,H)*5;
            }
            if(d<35) {
                if(p.kind==MOTOR) engine=min(3,engine+1);
                if(p.kind==LASER) power[PLASMA]=0;
                if(p.kind==PLASMA) power[LASER]=0;
                upgrade(p.kind);
                if(p.kind==NOVA) escort(0);
                if(p.kind==PULSE) {
                    if(power[PULSE]<=0) pulseDelay=0;
                    power[PULSE]=PULSE_DURATION;
                } else power[p.kind] = p.kind==NOVA?20:p.kind==3?1.6f:p.kind==2?4:9;
                if(p.kind==3) hull = min(5,hull+1);
                sound(p.kind==PULSE?PULSE_VOICE:VOICE+p.kind,width/2,1);
                burst(p,24,1);
                items.remove(i);
            } else if(p.life<=0) items.remove(i);
        }
        for(int i=0; i<rocks.size(); i++) {
            Body b = rocks.get(i);
            if(b==cargo) continue;
            if(b.kind==WARHEAD) {
                guideWarhead(b,dt);
                b.move(dt,width);
                continue;
            }
            b.move(dt,width);
            if(b.entering) {
                if(b==boss && kraken) hydra.step(this,dt);
                continue;
            }
            if(b.kind<STAR) b.timer-=dt;
            if(b.stun>0) {
                b.stun-=dt;
                b.vx*=1-6*dt; b.vy*=1-6*dt;
                continue;
            }
            if(b.kind==1 && b.maxHp>0) {
                float damage=1-b.hp/(float)b.maxHp;
                float speed=(float)hypot(b.vx,b.vy);
                if(damage>b.rage && speed>0 && speed<275) {
                    float boost=min(275/speed,1+.88f*(damage-b.rage));
                    b.vx*=boost;
                    b.vy*=boost;
                }
                b.rage=damage;
            }
            if(b.kind==HUNTER) hunt(b,dt);
            if(b.kind==BOT) {
                b.angle=(float)atan2(delta(ship.y-b.y,H),delta(ship.x-b.x,width));
                b.vx=268*(float)cos(b.angle);
                b.vy=268*(float)sin(b.angle);
            }
            if(b==boss) ram(dt);
            if(b.kind==STAR) {
                if(encounter==MINES && b.timer>0 && distance(b,ship)>192) {
                    b.vx=0;
                    b.vy=max(-138,min(138,(b.chargeAngle-b.y)*3));
                    continue;
                }
                b.timer=0;
                double course=atan2(delta(ship.y-b.y,H),delta(ship.x-b.x,width))+.94*sin(b.life*3);
                b.vx+=(185*cos(course)-b.vx)*dt*3;
                b.vy+=(185*sin(course)-b.vy)*dt*3;
            }
            for(int j=0;j<i;j++) {
                Body other=rocks.get(j);
                if(other.kind==WARHEAD || other.entering || b==boss || other==boss) continue;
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
        for(int i=rocks.size()-1;i>=0;i--) {
            Body b=rocks.get(i);
            if(b.burn>0) {
                int prev=(int)(b.burn*4);
                b.burn=max(0,b.burn-dt);
                if((int)(b.burn*4)<prev && --b.hp<=0) destroy(b);
            }
        }
        quakes(dt);
        if(hull<=0) return;
        laser(dt);
        for(int i=shots.size()-1; i>=0; i--) {
            Body s = shots.get(i);
            if(s.kind==MISSILE) seek(s,dt);
            s.move(dt,width);
            if(kraken && boss!=null && hydra.intercept(this,s)) {
                shots.remove(i);
                continue;
            }
            for(int j=rocks.size()-1; j>=0; j--) {
                Body b = rocks.get(j);
                if(b==s.parent || b.protection>0 || distance(b,s)>b.r*.75f+(s.kind==PLASMA?14:3)) continue;
                if(!b.entering && b.kind!=WARHEAD) {
                    b.vx += s.vx*9/mass(b);
                    b.vy += s.vy*9/mass(b);
                }
                if(b.kind<STAR && b.flash<=0 && debris.size()<96) {
                    Body flake=new Body();
                    flake.kind=b.kind;
                    flake.texture=theme;
                    flake.x=s.x;
                    flake.y=s.y;
                    flake.vx=b.vx-s.vx*.12f;
                    flake.vy=b.vy-s.vy*.12f;
                    flake.r=5;
                    flake.spin=15;
                    flake.life=.31f;
                    debris.add(flake);
                }
                b.flash = .065f;
                burst(s,5,b.kind);
                if(s.kind==PLASMA && tier(PLASMA)>=2) {
                    explode(s,38);
                    arc(b,1,tier(PLASMA)==3?2:1);
                }
                if(s.kind==FLAME && sector>=13 && b.burn<=0) b.burn=.78f;
                int damage=shotDamage(s);
                if(b.kind==DIAMOND && s.kind==PLASMA) damage=4;
                if(b==boss && phase==3 && (s.kind==0 || s.kind==PLASMA)) {
                    float x=delta(b.x-s.x,width), y=delta(b.y-s.y,H);
                    if(abs(x*s.vy-y*s.vx)<36*hypot(s.vx,s.vy)) damage*=2;
                }
                b.hp-=b.r<30?min(2,damage):damage;
                if(b.hp<=0) destroy(b);
                s.life = 0;
                break;
            }
            if(s.life<=0) shots.remove(i);
        }
        if(kraken && boss!=null && grace<=0) hydra.contact(this);
        if(janus) clearWarheads();
        if(titan && boss!=null && !boss.entering && grace<=0 && power[2]<=0 && distance(ship,blade)<72)
            impact(blade);
        if(grace<=0) for(Body b: rocks) {
            if(b==cargo || b.protection>0 || distance(b,ship)>b.r*(b==boss?.87f:.71f)+19) continue;
            if(b.kind==WARHEAD) {
                if(power[2]<=0) impact(b);
                destroy(b);
                break;
            }
            if(power[2]>0) {
                if(b.kind==HUNTER || b==boss) {
                    b.hp-=6;
                    b.flash=.15f;
                    grace=.75f;
                    if(b.hp<=0) destroy(b);
                } else {
                    b.hp-=10;
                    b.flash=.13f;
                    grace=.45f;
                    if(b.hp<=0) destroy(b);
                }
                break;
            }
            impact(b);
            break;
        }
        boolean waiting=encounter==SURVIVE || encounter==CONVOY && (convoys>0 || cargoDelay>0 || cargo!=null);
        if(hull>0 && !waiting && rocks.size()==(cargo==null?0:1)) {
            rocks.clear();
            finishSector();
        }
    }
}
