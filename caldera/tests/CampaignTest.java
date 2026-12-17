package fr.elotoha.caldera;

import static java.lang.Math.*;

class CampaignTest extends Arena {
    static final float STEP=1f/120;

    void enter(int level) {
        width=1152;
        random.setSeed(41);
        firing=false;
        thrustX=thrustY=0;
        start(level);
        banner=.001f;
        update(STEP);
        assert !incoming && !rocks.isEmpty();
    }

    void bossCycle() {
        enter(15);
        boss.entering=false;
        boss.hp=390;
        ram(STEP);
        assert phase==2 && detached>0;
        boss.hp=175;
        ram(STEP);
        assert phase==3;
        destroy(boss);
        update(STEP);
        assert completed==15 && sector==16 && launch && recap>0;
        thrustX=1;
        float startX=ship.x;
        for(int i=0;i<330;i++) update(STEP);
        assert ship.x!=startX && wreck==null && warp.active;
        int previousScore=score;
        firing=true;
        while(warp.active) {
            assert warp.time<21;
            thrustX=thrustY=0;
            for(Body b:warp.gates) if(b.kind==0) {
                thrustX=max(-1,min(1,(b.x-warp.x)*2.6f));
                thrustY=max(-1,min(1,(b.y-warp.y)*2.6f));
                break;
            }
            update(STEP);
        }
        System.out.println("Tunnel "+warp.time+" s, "+warp.rings+" rings, energy "+warp.energy);
        assert warp.energy>0 && warp.rings>=6 && score==previousScore+warp.points;
        assert power[NOVA]>0 && power[MISSILE]>0;
        for(int i=0;i<201;i++) update(STEP);
        assert sector==16 && !rocks.isEmpty();
        warp.begin(15);
        previousScore=score;
        int before=hull;
        warp.energy=1;
        warp.x=.96f;
        update(STEP);
        assert !warp.active && score==previousScore && hull==before;
    }

    void materials() {
        enter(2);
        Body blue=rocks.get(1);
        blue.x=235; blue.y=220; blue.vx=100; blue.vy=0;
        blue.entering=false;
        blue.hp/=2;
        update(STEP);
        assert blue.vx>120;
        Body gold=new Body();
        gold.kind=2;
        gold.r=blue.r;
        assert mass(gold)>4*mass(blue);
        enter(8);
        Body gem=rocks.get(0);
        gem.entering=false;
        gem.x=ship.x+240;gem.y=ship.y;
        ship.angle=0;
        firing=true;
        power[LASER]=9;
        for(int i=0;i<60;i++) laser(STEP);
        assert shots.stream().filter(s->s.kind==PRISM).count()==2;
        assert gem.hp<320;
    }

    void encounters() {
        enter(11);
        assert rocks.size()==22;
        enter(12);
        assert rocks.stream().filter(b->b.variant==2).count()==2;
        enter(13);
        assert cargo!=null && convoys==2;
        enter(16);
        assert rocks.size()==12;
        enter(21);
        assert rocks.stream().filter(b->b.kind==2).count()==3;
        enter(22);
        grace=60;
        for(int i=0;i<5420;i++) update(STEP);
        assert completed==22 && sector==23;
        enter(23);
        assert rocks.size()==2;
        enter(26);
        assert rocks.size()==9 && rocks.get(0).kind==DIAMOND;
        enter(3);
        hits=0; peak=4;
        rocks.clear();
        update(STEP);
        assert grade==5 && cleanBonus==5000 && timeBonus>0;
    }

    void upgrades() {
        enter(6);
        power[NOVA]=10;
        upgrade(NOVA);
        assert tier(NOVA)==2;
        upgrade(NOVA);
        assert tier(NOVA)==3;
        hull=1;
        impact(rocks.get(0));
        assert power[NOVA]==0 && hull==1 && grace>0;
        power[MISSILE]=2;
        firing=true;
        upgrade(MISSILE);
        assert tier(MISSILE)==3;
        update(STEP);
        assert shots.stream().filter(b->b.kind==MISSILE).count()==3;
    }

    public static void main(String[] args) {
        CampaignTest game=new CampaignTest();
        game.materials();
        game.encounters();
        game.upgrades();
        game.bossCycle();
    }
}
