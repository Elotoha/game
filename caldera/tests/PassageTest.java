package fr.elotoha.caldera;

import static java.lang.Math.*;

/** Exercise the flight plane, input, and scoring independently of the GPU. */
class PassageTest extends Arena {
    static final float DT=1f/120;

    Body obstacle(float x,float z,int kind) {
        Body b=new Body();
        b.x=x;
        b.life=z;
        b.kind=kind;
        b.r=kind==1?.18f:.30f;
        warp.gates.add(b);
        return b;
    }

    void reset() {
        width=1152;
        train();
        firing=false;
        thrustX=thrustY=0;
        warp.gates.clear();
    }

    void collisions() {
        reset();
        obstacle(0,.01f,0);
        obstacle(0,.05f,0);
        obstacle(.5f,.14f,0);
        update(DT);
        assert warp.rings==1 && warp.points==500;
        update(DT);
        assert warp.rings==2 && warp.chain==2 && warp.points==1050;
        for(int i=0;i<20;i++) update(DT);
        assert warp.rings==2 && warp.chain==0;
        reset();
        obstacle(0,.01f,1);
        for(int i=0;i<45;i++) update(DT);
        assert warp.energy==4 && hull==5;
        reset();
        obstacle(.07f,2,1);
        firing=true;
        for(int i=0;i<72;i++) update(DT);
        assert warp.gates.isEmpty() && warp.points==250 && warp.energy==5;
        reset();
        thrustX=1;
        for(int i=0;i<32;i++) update(DT);
        float release=warp.x;
        thrustX=0;
        for(int i=0;i<50;i++) update(DT);
        assert warp.x-release<.1f && abs(warp.vx)<.01f;
    }

    void course(int level,int hz) {
        reset();
        warp.begin(level);
        assert warp.gates.size()==35;
        float z=0;
        for(Body b:warp.gates) {
            assert b.life>z && b.life<Passage.path(20);
            assert hypot(b.x,b.y)+b.r<1;
            z=b.life;
        }
        firing=true;
        int n=(int)ceil(120./hz);
        for(int frame=0;frame<21*hz && warp.active;frame++) {
            for(Body b:warp.gates) if(b.kind==0 && b.life>0) {
                thrustX=max(-1,min(1,(b.x-warp.x)*2.1f));
                thrustY=max(-1,min(1,(b.y-warp.y)*2.1f));
                break;
            }
            for(int step=0;step<n;step++) update(1f/(hz*n));
        }
        assert !warp.active && warp.energy>0 && warp.rings==18;
        assert score==0 && sector==1 && power[NOVA]==0 && power[MISSILE]==0;
    }

    void loadout() {
        start(6);
        banner=.001f;
        update(DT);
        power[MISSILE]=2;
        firing=true;
        update(DT);
        assert abs(missileDelay-.34f)<.001f;
        upgrade(MISSILE);
        missileDelay=0;
        shots.clear();
        update(DT);
        assert shots.stream().filter(b->b.kind==MISSILE).count()==3 && abs(missileDelay-.69f)<.001f;
    }

    public static void main(String[] args) {
        PassageTest test=new PassageTest();
        test.collisions();
        for(int level=5;level<=60;level+=5)
            for(int hz:new int[]{30,60,90,120,144}) test.course(level,hz);
        test.loadout();
        System.out.println("60 flight runs, collisions and loadout OK");
    }
}
