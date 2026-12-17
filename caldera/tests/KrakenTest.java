package fr.elotoha.caldera;

import static java.lang.Math.*;

final class KrakenTest extends Arena {
    static final float DT=1f/120;
    int medals;
    @Override void award(int level,int rating) {medals++;}

    void setup() {
        width=1152;
        start(25);
        banner=0;
        update(DT);
        assert kraken && rocks.size()==1 && boss.krakenHull;
        ship.x=960;ship.y=300;
        ship.angle=aim=(float)PI;
        boss.entering=false;
        boss.x=530;boss.y=300;boss.angle=0;
        boss.vx=boss.vy=0;
        hydra.reset(this);
        for(int i=0;i<60;i++) hydra.step(this,DT);
    }

    void defend() {
        setup();
        float start=boss.angle;
        for(int i=0;i<6;i++) {
            Kraken.Arm a=hydra.guard;
            assert a!=null && a.hp>0 && a.tip().r>32;
            assert abs(a.tip().y-ship.y)<3 && a.tip().x>boss.x+135;
            int hp=a.hp;
            Body shot=new Body();
            shot.x=a.tip().x;shot.y=a.tip().y;
            shots.add(shot);
            update(DT);
            assert !shots.contains(shot) && a.hp==hp-1 && boss.hp==bossHealth;
            hydra.damage(this,a,a.hp);
            assert hydra.opening>.45f && hydra.guard==null;
            for(int j=0;j<320;j++) hydra.step(this,DT);
            assert a.hp==0 && hydra.guard!=a;
            if(i==0) assert abs(boss.angle-start)>.9f;
        }
        assert hydra.guard==null;
        firing=true;power[LASER]=5;
        laser(.1f);
        assert beamTarget==boss;
    }
    void laserShield() {
        setup();
        firing=true;power[LASER]=5;
        Kraken.Arm a=hydra.guard;
        laser(DT);
        assert beamTarget==a && beamLength<distance(boss,ship)-boss.r;
        for(int j=0;j<300 && a.hp>0;j++) laser(DT);
        assert a.hp==0 && beamLocked && beamTarget==null && boss.hp==bossHealth;
        firing=false;
    }
    void wrap() {
        setup();
        ship.x=202;boss.x=width-80;
        hydra.step(this,DT);
        Body p=hydra.guard.tip();
        assert p.x>width;
        Body shot=new Body();
        shot.x=p.x-width;shot.y=p.y;
        assert hydra.intercept(this,shot);
        ship.x=shot.x;ship.y=shot.y;
        hydra.contact(this);
        assert hull==4;
    }
    void campaign() {
        startDuel();
        banner=0;
        update(DT);
        destroy(boss);
        update(DT);
        assert duel && recap>0 && medals==0;
        for(int i=0;i<320;i++) update(DT);
        assert duelDone && !warp.active;
        start(55);
        assert !duel && !duelDone && kraken;
        banner=0;
        update(DT);
        destroy(boss);
        update(DT);
        assert medals==1 && launch;
        for(int i=0;i<320;i++) update(DT);
        assert warp.active;
    }
    public static void main(String[] args) {
        KrakenTest t=new KrakenTest();
        t.defend();t.laserShield();t.wrap();t.campaign();
    }
}
