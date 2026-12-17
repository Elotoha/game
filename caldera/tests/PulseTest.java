package fr.elotoha.caldera;

/** The emitter belongs to a timed pickup, independently of the sector loadout. */
class PulseTest extends Arena {
    static final float DT=1f/120;
    int voices;

    @Override void sound(int id,float x,float pitch) {
        if(id==PULSE_VOICE) voices++;
    }
    void advance(int ticks) {
        for(int i=0;i<ticks;i++) update(DT);
    }
    void setup(int level) {
        width=1152;
        start(level);
        banner=0;
        update(DT);
        rocks.clear();
        boss=null;
        enemyDelay=cargoDelay=-1;
        Body distant=new Body();
        distant.x=70;distant.y=H/2;
        rock(distant,92);
    }
    void collect() {
        int count=voices;
        Body capsule=new Body();
        capsule.kind=PULSE;capsule.life=4;
        capsule.x=ship.x;capsule.y=ship.y;
        items.add(capsule);
        update(DT);
        assert items.isEmpty() && voices==count+1;
        assert power[PULSE]==PULSE_DURATION && tier(PULSE)==1;
    }
    void check(int sector) {
        setup(sector);
        int before=waveId;
        advance(600);
        assert pulse.r==0 && echo==0 && waveId==before;
        collect();
        advance(1);
        assert pulse.r>0 && waveId==before+1;
        advance(1201);
        int expected=before+(sector>=11?6:3);
        assert waveId==expected && power[PULSE]<=0 && pulse.r==0 && echo==0;
        advance(600);
        assert waveId==expected;
    }
    void refresh() {
        setup(16);
        collect();
        advance(245);
        int count=waveId;
        collect();
        advance(1);
        assert waveId==count;
        advance(280);
        assert waveId==count+1 && echo>0;
        power[PULSE]=DT;
        advance(120);
        assert echo==0 && pulse.r==0 && waveId==count+1;
        start(20);
        assert power[PULSE]==0 && pulse.r==0;
    }
    void drop() {
        setup(4);
        for(int n=0;n<rewards.length;n++) {
            Body b=new Body();
            b.kind=STAR;b.r=34;
            rocks.add(b);
            destroy(b);
        }
        assert items.stream().filter(b->b.kind==PULSE).count()==1;
        assert power[PULSE]<=0;
    }
    public static void main(String[] args) {
        PulseTest t=new PulseTest();
        for(int sector:new int[]{1,4,11,16,25}) t.check(sector);
        t.refresh();
        t.drop();
    }
}
