package fr.elotoha.caldera;

import static java.lang.Math.*;

class JanusTest extends Arena {
    static final float DT=1f/120;

    void setup(int sector) {
        width=1152;
        firing=false;
        random.setSeed(22);
        start(sector);
        banner=0;
        update(DT);
    }

    void fireControl() {
        for(int tier=1;tier<=3;tier++) {
            setup(tier==1?1:6);
            upgrades[MISSILE]=tier;
            power[MISSILE]=5;
            for(int i=0;i<60;i++) update(DT);
            assert shots.stream().noneMatch(b->b.kind==MISSILE);
            firing=true;
            update(DT);
            assert shots.stream().filter(b->b.kind==MISSILE).count()==(tier==3?3:1);
            Body launched=shots.stream().filter(b->b.kind==MISSILE).findFirst().get();
            firing=false;
            update(DT);
            assert shots.contains(launched);
            shots.clear();
            for(int i=0;i<100;i++) update(DT);
            assert shots.stream().noneMatch(b->b.kind==MISSILE);
            firing=true;
            update(DT);
            assert shots.stream().anyMatch(b->b.kind==MISSILE);
        }
    }

    void position() {
        setup(20);
        assert janus && boss!=null && rocks.size()==1;
        boss.entering=false;
        boss.x=270;
        boss.y=ship.y;
        ship.x=500;
        launchDelay=0;
    }

    void geometry() {
        position();
        ram(DT);
        assert boss.vx>0 && abs(boss.vy)<.001f;
        Body heavy=rocks.get(1);
        assert heavy.kind==WARHEAD && !heavy.guided && heavy.x<boss.x;
        assert heavy.vx<0 && abs(heavy.vy)<.001f;
        heavy.move(.7f,width);
        assert heavy.x>ship.x;
        ship.y+=100;
        ram(DT);
        assert boss.vx>0 && boss.vy>0;
        ship.y=boss.y;
        boss.hp=round(.35f*bossHealth);
        ram(DT);
        assert phase==3 && broadsides;
        launchDelay=0;
        ram(DT);
        assert rocks.size()==4 && boss.vx>0;
        Body top=rocks.get(2),bottom=rocks.get(3);
        assert top.guided && bottom.guided && top.vy<0 && bottom.vy>0;
        assert abs(top.vx)<.001f && abs(bottom.vx)<.001f;
        for(int i=0;i<120;i++) {
            guideWarhead(top,DT);
            top.move(DT,width);
            assert abs(top.vx)<.001f;
        }
        float old=top.angle;
        guideWarhead(top,DT);
        assert top.vx>0 && abs(top.angle-old)<=SEEK_TURN*DT+.00001f;
        destroy(boss);
        update(DT);
        assert rocks.isEmpty() && sector==21 && launch;
        setup(50);
        assert janus;
        setup(10);
        assert frost && !janus;
        setup(15);
        assert titan && !janus;
    }

    void interception(boolean guided) {
        position();
        launchDelay=5;
        launchWarhead((float)PI,guided);
        Body m=rocks.get(1);
        int before=kills;
        for(int i=0;i<m.hp;i++) {
            Body shot=new Body();
            shot.x=m.x;
            shot.y=m.y;
            shot.life=.2f;
            shots.add(shot);
        }
        update(DT);
        assert !rocks.contains(m) && kills==before && items.isEmpty() && hull==5;
        launchWarhead((float)PI,guided);
        m=rocks.get(1);
        m.x=ship.x;
        m.y=ship.y;
        grace=0;
        update(DT);
        assert !rocks.contains(m) && hull==(guided?4:3);
    }

    public static void main(String[] args) {
        JanusTest t=new JanusTest();
        t.fireControl();
        t.geometry();
        t.interception(false);
        t.interception(true);
        System.out.println("Janus and player missile controls OK");
    }
}
