import com.unciv.UncivGame;
import com.unciv.logic.*;
import com.unciv.logic.city.City;
import com.unciv.logic.civilization.*;
import com.unciv.logic.files.*;
import com.unciv.logic.map.*;
import com.unciv.logic.map.tile.*;
import com.unciv.logic.map.mapunit.MapUnit;
import com.unciv.models.metadata.*;
import com.unciv.models.ruleset.*;
import com.badlogic.gdx.files.FileHandle;
import java.util.*;

public class Make {
  static int W=92, H=68;
  // "java Make small" builds the second scenario: the same war on a map half as wide and half as tall
  static boolean SMALL=false;
  static final double LON0=11, LON1=48.5, LAT0=41.5, LAT1=61.5;
  static TileMap map; static Ruleset rules;
  static Map<Tile,double[]> geo = new LinkedHashMap<>();
  static final String G="Germany", R="Russia";

  static double[][] poly(double... v){double[][] p=new double[v.length/2][];for(int i=0;i<p.length;i++)p[i]=new double[]{v[2*i],v[2*i+1]};return p;}
  static boolean in(double[][] p,double x,double y){boolean c=false;for(int i=0,j=p.length-1;i<p.length;j=i++)if((p[i][1]>y)!=(p[j][1]>y)&&x<(p[j][0]-p[i][0])*(y-p[i][1])/(p[j][1]-p[i][1])+p[i][0])c=!c;return c;}
  static double dist(double[][] l,double x,double y){double best=1e9;for(int i=0;i+1<l.length;i++){double ax=(l[i][0]-x)*.6,ay=l[i][1]-y,bx=(l[i+1][0]-x)*.6,by=l[i+1][1]-y,dx=bx-ax,dy=by-ay;double t=Math.max(0,Math.min(1,-(ax*dx+ay*dy)/(dx*dx+dy*dy+1e-9)));best=Math.min(best,Math.hypot(ax+t*dx,ay+t*dy));}return best;}

  static final double[][][] SEAS={
    // Baltic, Gulf of Finland, Gulf of Riga
    poly(11,54.0,14,54.0,16.5,54.5,18.5,54.8,19.6,54.4,20.0,54.95,21,55.3,21,57,22.4,57.6,23.2,57.1,24.1,57.1,24.4,58.2,23.5,58.5,23.4,59.2,25,59.5,28,59.5,30.1,59.85,30.1,60.2,28,60.6,25,60.15,22.5,60.0,21.3,60.8,21.3,62,17.5,62,17.3,61,19,60,18.8,59.3,16.8,58.3,16.3,56.5,14.5,56.0,13,55.4,12.6,56.2,11,57.5,11,55.5),
    // Black Sea
    poly(27.6,43.0,28.7,43.8,29.7,45.2,30.8,46.5,32,46.4,33.5,46.1,32.6,45.3,33.5,44.4,35.3,45.0,36.6,45.2,37.3,44.9,39,43.9,41.6,42.3,41,41,29,41,28,42),
    // Azov
    poly(35,45.6,35,46.3,37,46.9,39.3,47.2,38.5,46.3,37.5,45.4,36,45.5),
    // Caspian
    poly(49,46.7,47.2,45.0,46.8,44.2,47.6,43.2,48,42.2,49,41,50,47),
    // Adriatic
    poly(11,45.3,12.5,45.6,13.8,45.7,15,44.8,17,43.2,19,41.8,19,41,11,41),
    // Lake Ladoga, Lake Onega, Lake Peipus
    poly(31,59.9,33,60.1,32.8,61.0,31,61.7,30.2,61.0),
    poly(34.6,61.0,36,61.0,35.6,62,34.5,62),
    poly(27.2,58.2,28,58.1,27.8,59.0,27.0,58.9)};

  static final double[][][] RIVERS={
    poly(19,49.7,19.9,50.05,21.8,50.6,21.2,51.6,21.0,52.25,18.7,52.9,18.9,54.4),           // Vistula
    poly(18.3,50.0,17,51.1,15,52.1,14.6,52.8,14.3,53.8),                                    // Oder
    poly(16,48.3,19,47.8,19,45.8,20.5,44.8,22.7,44.6,25,43.7,27,44.1,28.2,45.4,29.7,45.2),  // Danube
    poly(32,55.6,32.0,54.8,30.4,54.5,30.3,53.0,30.5,50.5,32,49.4,35,48.45,35.1,47.8,32.6,46.6), // Dnieper
    poly(23.8,50.8,23.7,52.1,21.0,52.45),                                                   // Bug
    poly(23.9,53.7,23.9,54.9,21.3,55.3),                                                    // Neman
    poly(31,56.8,29,55.3,27,55.8,24.1,56.95),                                               // Daugava
    poly(26,48.6,28,48.2,29.5,47,30.3,46.3),                                                // Dniester
    poly(38.3,54,39.2,51.7,40.5,50,43,49.5,43.5,48.7,41,47.5,39.7,47.2),                     // Don
    poly(34,57,36,56.8,38.5,57.8,40,57.6,44,56.3,47.5,56.2,48.5,54.5,47,51.5,45,49.5,44.5,48.7,46,47.5,47.8,46) };

  static final double[][] CARPATHIANS=poly(18.5,49.3,20,49.2,22,49.2,23.5,48.6,24.8,47.7,25.8,46.5,26.2,45.7,24.5,45.4,23,45.3);
  static final double[][] CAUCASUS=poly(39,43.9,41.5,43.3,43.5,42.9,45.5,42.5,47.5,41.7);
  static final double[][] ALPS=poly(11,47.1,13,47.1,14.8,47.4);
  static final double[][] BALKAN=poly(15.5,44.8,18,43.6,20,42.5,23,42.7,25.5,42.7);

  // smaller rivers run along tile edges: they can be crossed, at a penalty (no blocking, no bridges needed)
  static final double[][][] MINOR={
    // north
    poly(31.3,58.3,32.3,59.5,32.3,60.0),                 // Volkhov
    poly(31.0,56.2,31.5,57.2,31.3,58.0),                 // Lovat
    poly(29.5,56.0,28.3,57.0,28.4,57.8,28.0,58.0),       // Velikaya
    poly(28.3,59.4,28.0,58.9),                           // Narva
    poly(25.0,54.7,26.0,55.3,27.0,54.9),                 // Neris
    // centre
    poly(37.5,54.0,36.0,54.3,35.0,54.9,34.0,55.0),       // Ugra
    poly(36.0,53.0,36.3,54.3,38.0,55.0,39.7,54.6,41.0,55.0,42.5,55.7,44.0,56.3), // Oka
    poly(28.3,54.7,29.0,54.0,29.3,53.2,30.0,52.4),       // Berezina
    poly(32.0,54.5,31.0,53.5,31.0,52.4,30.6,51.5),       // Sozh
    poly(24.5,51.8,26.0,52.1,28.0,52.1,29.3,52.0,30.5,51.3), // Pripyat
    poly(33.5,54.3,33.3,53.0,32.5,52.3,31.8,51.5,30.6,50.6), // Desna
    poly(36.3,51.4,34.5,51.3,33.0,51.4,32.0,51.5),       // Seim
    poly(35.5,51.0,34.3,50.2,33.4,49.3),                 // Psel
    poly(36.0,50.5,34.6,49.7,34.0,49.0),                 // Vorskla
    poly(36.6,50.9,37.3,49.2,38.5,48.9,40.0,48.4,40.8,47.6), // Donets
    poly(36.8,50.7,37.8,49.8,37.4,49.2),                 // Oskol
    poly(43.5,52.5,42.5,51.5,42.0,50.6,42.5,49.6),       // Khoper
    poly(45.0,53.0,45.5,54.0,46.5,55.3,46.8,56.0),       // Sura
    poly(27.0,49.5,28.6,49.1,30.0,48.3,31.3,47.8,32.0,46.9), // Southern Bug
    poly(27.0,50.6,28.6,50.4,29.8,50.9,30.4,51.0),       // Teterev
    // west and south
    poly(19.3,50.6,18.6,52.0,17.0,52.4,15.2,52.7,14.6,52.6),  // Warta
    poly(19.8,50.9,20.5,51.5,21.2,51.8),                 // Pilica
    poly(23.8,53.0,22.5,53.2,21.5,53.0,21.0,52.45),      // Narew
    poly(22.9,49.2,22.8,49.9,21.8,50.6),                 // San
    poly(24.5,48.0,26.0,48.4,27.0,47.5,28.1,46.5,28.2,45.5),  // Prut
    poly(25.8,47.8,26.8,46.8,27.4,45.8,28.0,45.4),       // Siret
    poly(24.3,45.5,24.4,43.8),                           // Olt
    poly(24.0,48.0,22.0,48.3,20.5,47.6,20.2,46.3,20.3,45.3),  // Tisza
    poly(25.0,46.6,23.6,46.1,21.5,46.2,20.2,46.3),       // Mures
    poly(15.5,46.5,17.0,46.1,18.8,45.5),                 // Drava
    poly(15.0,46.1,16.0,45.8,18.0,45.1,20.4,44.8),       // Sava
    // Caucasus
    poly(42.0,43.7,41.1,45.0,39.0,45.1,37.5,45.3),       // Kuban
    poly(43.8,43.3,44.7,43.7,45.7,43.5,46.9,43.8),       // Terek
    poly(40.3,47.2,42.0,46.5,44.0,46.0) };               // Manych

  // corner of three tiles; rivers walk from corner to corner
  static double[] mid(Set<Tile> c){double x=0,y=0;for(Tile t:c){x+=geo.get(t)[0];y+=geo.get(t)[1];}return new double[]{x/3,y/3};}
  static void minorRivers(){
    Map<Set<Tile>,double[]> corner=new HashMap<>(); Map<Tile,List<Set<Tile>>> at=new HashMap<>();
    for(Tile a:geo.keySet()) for(Tile b:nb(a)) for(Tile c:nb(a)) if(b!=c&&nb(b).contains(c)){Set<Tile> k=Set.of(a,b,c); if(!corner.containsKey(k)){corner.put(k,mid(k)); for(Tile t:k) at.computeIfAbsent(t,x->new ArrayList<>()).add(k);}}
    int edges=0;
    // the small map gets only the best known ones, so it does not fill up with rivers
    Set<Integer> onSmall=new HashSet<>(); for(int n=0;n<MINOR.length;n++){double x=MINOR[n][0][0],y=MINOR[n][0][1];
      for(double[] w:new double[][]{{36.0,53.0},{24.5,51.8},{33.5,54.3},{36.6,50.9},{27.0,49.5},{19.3,50.6},{24.5,48.0},{24.0,48.0}}) if(x==w[0]&&y==w[1]) onSmall.add(n);}
    List<double[][]> wanted=new ArrayList<>(); for(int m=0;m<MINOR.length;m++) if(!SMALL||onSmall.contains(m)) wanted.add(MINOR[m]);
    if(SMALL) for(int r:EDGE_ON_SMALL) wanted.add(RIVERS[r]);
    for(double[][] l:wanted){ for(int i=0;i+1<l.length;i++){ double[] p=l[i],q=l[i+1]; Set<Tile> from=nearest(corner,p), to=nearest(corner,q);
      Map<Set<Tile>,Double> cost=new HashMap<>(); Map<Set<Tile>,Set<Tile>> prev=new HashMap<>(); cost.put(from,0.0);
      PriorityQueue<Object[]> open=new PriorityQueue<>(Comparator.comparingDouble(o->(double)o[0])); open.add(new Object[]{0.0,from});
      while(!open.isEmpty()){Object[] o=open.poll(); @SuppressWarnings("unchecked") Set<Tile> k=(Set<Tile>)o[1]; if(k.equals(to))break; if((double)o[0]>cost.get(k))continue;
        for(Tile t:k) for(Set<Tile> n:at.get(t)){ int shared=0; for(Tile x:n) if(k.contains(x))shared++; if(shared!=2)continue;
          double c=cost.get(k)+1+3*away(corner.get(n),p,q); if(c<cost.getOrDefault(n,1e18)){cost.put(n,c);prev.put(n,k);open.add(new Object[]{c,n});}}}
      for(Set<Tile> k=to;prev.containsKey(k);k=prev.get(k)){ List<Tile> e=new ArrayList<>(); for(Tile t:k) if(prev.get(k).contains(t))e.add(t);
        if(land(e.get(0))||bt(e.get(0)).equals("Mountain")) if(!water(e.get(1))&&!water(e.get(0))&&!e.get(0).isConnectedByRiver(e.get(1))){e.get(0).setConnectedByRiver(e.get(1),true,false);edges++;} }}}
    System.out.println("minor river edges="+edges);
  }
  static Set<Tile> nearest(Map<Set<Tile>,double[]> corner,double[] p){Set<Tile> b=null;double bd=1e9;for(var e:corner.entrySet()){double d=Math.hypot((e.getValue()[0]-p[0])*.6,e.getValue()[1]-p[1]);if(d<bd){bd=d;b=e.getKey();}}return b;}
  // distance from point m to the stretch p-q
  static double away(double[] m,double[] p,double[] q){double ax=(q[0]-p[0])*.6,ay=q[1]-p[1],bx=(m[0]-p[0])*.6,by=m[1]-p[1];
    double u=Math.max(0,Math.min(1,(ax*bx+ay*by)/(ax*ax+ay*ay+1e-9)));return Math.hypot(bx-u*ax,by-u*ay);}

  static double hash(int a,int b){long h=a*374761393L+b*668265263L; h=(h^(h>>>13))*1274126177L; return ((h^(h>>>16))&0xffff)/65535.0;}
  static double noise(double x,double y){int a=(int)Math.floor(x),b=(int)Math.floor(y);double u=x-a,v=y-b;u=u*u*(3-2*u);v=v*v*(3-2*v);
    return (hash(a,b)*(1-u)+hash(a+1,b)*u)*(1-v)+(hash(a,b+1)*(1-u)+hash(a+1,b+1)*u)*v;}
  static Tile near(double lon,double lat){Tile b=null;double bd=1e9;for(Map.Entry<Tile,double[]> e:geo.entrySet()){double d=Math.hypot((e.getValue()[0]-lon)*.6,e.getValue()[1]-lat);if(d<bd){bd=d;b=e.getKey();}}return b;}
  static void terrain(Tile t,String base,String... f){t.setBaseTerrain(rules.getTerrains().get(base));for(String s:f)t.addTerrainFeature(s);t.setTerrainTransients();}
  static String bt(Tile t){try{var f=Tile.class.getDeclaredField("baseTerrain");f.setAccessible(true);return (String)f.get(t);}catch(Exception e){throw new RuntimeException(e);}}
  static boolean water(Tile t){return bt(t).equals("Coast")||bt(t).equals("Ocean")||bt(t).equals("Lakes");}

  static String side(double x,double y){
    if(x>=20&&x<22.2&&y>55.2&&y<56.1) return G;          // Memel
    if(x>27.5&&x<30&&y>60.2&&y<61.2) return R;           // Vyborg
    if(y>60.0&&x>=21&&x<30) return G;                    // Finland
    if(y>59.5&&x>=21&&x<28.5&&y>60) return G;
    if(y>60.6&&x>=30) return R;
    if(x<19&&y>55.3) return null;                        // Sweden
    if(y>55.7) return x>=21?R:G;
    if(y<43.8&&x<30) return null;                        // neutral Balkans, Turkey
    if(y<42.2&&x<42) return null;
    double[][] f=poly(21.0,55.7,22.7,54.4,23.3,52.8,23.8,52.1,23.8,50.8,22.7,49.7,22.7,49.0,24.8,48.1,26.6,48.3,28.2,46.6,28.4,45.5,29.6,45.0,30,43);
    double bx=30; for(int i=0;i+1<f.length;i++){double[] a=f[i],b=f[i+1]; if(y<=a[1]&&y>=b[1]){bx=a[0]+(b[0]-a[0])*(a[1]-y)/(a[1]-b[1]+1e-9);break;}}
    return x<bx?G:R;
  }

  static double cross(double[] a,double[] b,double[] c){return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);}
  static boolean cut(double[] a,double[] b,double[] c,double[] d){return cross(a,b,c)*cross(a,b,d)<0&&cross(c,d,a)*cross(c,d,b)<0;}

  static void buildMap(){
    map=new TileMap(W,H,rules,false);
    int minC=1000,maxC=-1000,minR=1000,maxR=-1000;
    for(Tile t:map.getValues()){int c=HexMath.INSTANCE.getColumn(t.getPosition()),r=HexMath.INSTANCE.getRow(t.getPosition());minC=Math.min(minC,c);maxC=Math.max(maxC,c);minR=Math.min(minR,r);maxR=Math.max(maxR,r);}
    for(Tile t:map.getValues()){int c=HexMath.INSTANCE.getColumn(t.getPosition());int tr=t.getPosition().getX()+t.getPosition().getY();
      int minTr=2*minR, maxTr=2*maxR+1;
      geo.put(t,new double[]{LON0+(LON1-LON0)*(c-minC)/(double)(maxC-minC), LAT0+(LAT1-LAT0)*(tr-minTr)/(double)(maxTr-minTr)});}
    Random rnd=new Random(1941);
    for(Tile t:geo.keySet()){double x=geo.get(t)[0],y=geo.get(t)[1];
      boolean sea=false;for(double[][] s:SEAS) if(in(s,x,y)) sea=true;
      if(sea){terrain(t,"Ocean");continue;}
      double n=.65*noise(x*1.3,y*2.1)+.35*rnd.nextDouble(); n=Math.max(0,Math.min(1,(n-.5)*1.7+.5));
      if(dist(CAUCASUS,x,y)<.45||(dist(CARPATHIANS,x,y)<.3&&n<.5)||(dist(ALPS,x,y)<.45)) {terrain(t,"Mountain");continue;}
      // climate borders wander (large bends) and are patchy (small ones)
      double cl=y+(noise(x*.33+7,y*.45+3)-.5)*3.6+(noise(x*1.1+19,y*1.6+5)-.5)*2.2;
      double east=x+(noise(y*.6+11,x*.4)-.5)*4;
      String base = cl>50?"Grassland":"Plains";
      if(east>43&&cl<47.5) base = n<.5?"Desert":"Plains";
      if(y>59.5&&n<.4) base="Tundra";
      terrain(t,base);
      if(dist(CARPATHIANS,x,y)<.9||dist(CAUCASUS,x,y)<1.1||dist(BALKAN,x,y)<1.0||dist(ALPS,x,y)<1.2){terrain(t,base.equals("Desert")?"Plains":base,"Hill");if(rnd.nextDouble()<.35)t.addTerrainFeature("Forest");}
      else if(x>24.5&&x<30.5&&y>51.3&&y<52.8&&n<.75) terrain(t,"Grassland","Marsh");
      else if(cl>56&&n<.55) t.addTerrainFeature("Forest");
      else if(cl>53&&n<.3) t.addTerrainFeature("Forest");
      else if(cl>50&&n<.14) t.addTerrainFeature("Forest");
      else if(n>.93&&!base.equals("Desert")) t.addTerrainFeature("Hill");
      t.setTerrainTransients();
    }
    for(Tile t:geo.keySet()) if(water(t)) for(Tile o:(Iterable<Tile>)()->t.getNeighbors().iterator()) if(!water(o)){terrain(t,"Coast");break;}
    map.assignContinents(TileMap.AssignContinentsMode.Assign);
  }

  // hub name, side, longitude, latitude, districts:
  // B barracks, T tank works, A aircraft works, R arsenal, S shipyard, F airfield, O oil field, M town, X fortress
  static final Object[][] HUBS={
    {"Berlin",G,13.4,52.5,"MTTARBFLL"},{"Moscow",R,37.6,55.75,"MTTAARBBFLL"},
    {"Hamburg",G,11.8,53.6,"SSML"},{"Stettin",G,14.7,53.3,"SB"},{"Breslau",G,17.0,51.0,"MBR"},{"Leipzig",G,12.4,51.3,"MABLK"},
    {"Konigsberg",G,20.6,54.6,"XBSF"},{"Danzig",G,18.5,54.2,"SSB"},{"Posen",G,16.9,52.4,"MBF"},{"Warsaw",G,21.0,52.2,"MBBFL"},
    {"Krakow",G,19.9,50.0,"MBR"},{"Prague",G,14.4,50.1,"MTTRLK"},{"Vienna",G,16.4,48.2,"MTAFL"},{"Budapest",G,19.3,47.3,"MBR"},
    {"Bucharest",G,26.1,44.7,"MBBF"},{"Helsinki",G,24.9,60.6,"MBS"},{"Lublin",G,22.2,51.2,"BF"},{"Suwalki",G,21.9,54.0,"FB"},
    {"Iasi",G,27.0,47.0,"BF"},{"Ploiesti",G,25.6,45.3,"OOOO"},{"Silesia",G,18.2,50.3,"RMK"},{"Leuna",G,11.7,50.6,"OOOK"},{"Zistersdorf",G,17.3,48.6,"OO"},{"Munich",G,11.9,48.3,"MAL"},
    {"Leningrad",R,30.6,59.5,"MTRBSSFL"},{"Kiev",R,30.9,50.4,"MBBRF"},{"Kharkov",R,36.3,50.0,"MTTAFL"},{"Gorky",R,43.6,56.0,"MTTRLK"},
    {"Stalingrad",R,43.8,48.9,"MTRBK"},{"Minsk",R,27.8,53.8,"MBBF"},{"Smolensk",R,32.6,54.8,"XBF"},{"Riga",R,24.5,56.5,"MBS"},
    {"Vilnius",R,25.3,54.7,"MBF"},{"Lvov",R,24.6,49.8,"MBF"},{"Brest",R,24.3,52.1,"XB"},{"Odessa",R,30.8,46.9,"MSB"},
    {"Sevastopol",R,33.8,44.9,"XSF"},{"Dnepropetrovsk",R,35.6,48.3,"MBRK"},{"Stalino",R,37.8,47.9,"MRB"},{"Rostov",R,39.9,47.6,"MBF"},
    {"Voronezh",R,39.6,51.7,"MAF"},{"Kuibyshev",R,47.6,53.0,"MAAFLK"},{"Yaroslavl",R,40.2,57.9,"MB"},{"Tula",R,37.6,54.0,"RRK"},
    {"Kazan",R,47.6,55.4,"MABL"},{"Saratov",R,45.0,51.6,"MBF"},{"Kalinin",R,35.6,56.8,"BF"},{"Bryansk",R,34.2,53.2,"BF"},
    {"Maikop",R,40.3,44.8,"OOO"},{"Grozny",R,45.4,43.7,"OOOO"},{"Drohobych",R,23.8,49.0,"O"},{"Buguruslan",R,46.5,54.0,"OOO"},{"Vologda",R,40.0,59.3,"MB"},
    // added cities
    {"Tallinn",R,24.8,59.3,"MSBF"},{"Novgorod",R,31.3,58.4,"MBF"},{"Penza",R,45.0,53.2,"MRBF"},{"Zhytomyr",R,28.6,50.2,"MBF"},
    {"Cluj",G,23.6,46.7,"MBF"},{"Zagreb",G,16.0,45.8,"MBF"},
    // airfields, German side
    {"Dresden",G,13.7,51.0,"F"},{"Lodz",G,19.5,51.7,"F"},{"Bydgoszcz",G,18.0,53.2,"F"},{"Graz",G,15.4,47.1,"F"},{"Debrecen",G,21.5,47.6,"F"},
    {"Belgrade",G,20.6,44.3,"F"},{"Constanta",G,28.2,44.4,"F"},{"Tampere",G,23.8,61.1,"F"},
    // airfields, Soviet side
    {"Pskov",R,28.4,57.8,"F"},{"Velikiye Luki",R,30.5,56.3,"F"},{"Petrozavodsk",R,34.2,61.0,"F"},{"Cherepovets",R,37.9,59.1,"F"},
    {"Mogilev",R,30.8,53.7,"F"},{"Gomel",R,31.2,52.4,"F"},{"Rovno",R,26.3,50.7,"F"},{"Vinnytsia",R,28.6,49.1,"F"},{"Chernigov",R,31.6,51.4,"F"},
    {"Kirovograd",R,32.3,48.5,"F"},{"Melitopol",R,35.3,46.9,"F"},{"Kursk",R,36.3,51.7,"F"},{"Orel",R,36.2,52.9,"F"},{"Ryazan",R,39.8,54.5,"F"},
    {"Tambov",R,41.5,52.7,"F"},{"Borisoglebsk",R,42.0,51.2,"F"},{"Arzamas",R,43.3,55.2,"F"},{"Ulyanovsk",R,47.3,54.4,"F"},
    {"Salsk",R,41.6,46.4,"F"},
    // rail stations
    {"Kustrin",G,15.4,52.6,"J"},{"Kutno",G,19.3,52.2,"J"},{"Katowice",G,19.0,50.3,"J"},{"Baranovichi",R,26.0,53.1,"J"},{"Orsha",R,30.0,54.5,"J"},
    {"Vyazma",R,34.3,55.2,"J"},{"Bologoye",R,34.0,57.8,"J"},{"Shepetovka",R,27.1,50.2,"J"},{"Bakhmach",R,32.8,51.2,"J"},{"Lozovaya",R,36.3,48.9,"J"},
    {"Michurinsk",R,40.5,52.9,"J"},{"Liski",R,39.0,50.6,"J"},{"Krasnodar",R,39.0,45.2,"F"},{"Elista",R,44.2,46.3,"F"},{"Astrakhan",R,47.0,46.6,"F"}};


  // small towns, only there to be fought over: name, longitude, latitude
  static final Object[][] TOWNS={
    // Baltic and north
    {"Narva",28.2,59.4},{"Tartu",26.7,58.4},{"Parnu",24.5,58.4},{"Valmiera",25.4,57.5},{"Liepaja",21.0,56.5},{"Siauliai",23.3,55.9},
    {"Panevezys",24.4,55.7},{"Rezekne",27.3,56.5},{"Staraya Russa",31.4,58.0},{"Luga",29.9,58.7},{"Vyborg",28.7,60.7},{"Tikhvin",33.5,59.6},
    {"Borovichi",33.9,58.4},{"Rzhev",34.3,56.3},{"Torzhok",35.0,57.0},{"Volokolamsk",36.0,56.0},{"Vladimir",40.4,56.1},{"Kostroma",40.9,57.8},
    // Belarus and the centre
    {"Lida",25.3,53.9},{"Molodechno",26.9,54.3},{"Borisov",28.5,54.2},{"Vitebsk",30.2,55.2},{"Bobruisk",29.2,53.1},{"Slutsk",27.6,53.0},
    {"Pinsk",26.1,52.1},{"Mozyr",29.3,52.0},{"Roslavl",32.9,53.9},{"Kaluga",36.3,54.5},{"Mozhaisk",36.0,55.5},{"Kolomna",38.8,55.1},
    {"Yelets",38.5,52.6},{"Lipetsk",39.6,52.6},{"Saransk",45.2,54.2},{"Syzran",48.4,53.2},{"Murom",42.0,55.6},
    // Ukraine and the south
    {"Kovel",24.7,51.2},{"Tarnopol",25.6,49.6},{"Stanislau",24.7,48.9},{"Chernowitz",25.9,48.3},{"Korosten",28.6,51.0},{"Berdichev",28.6,49.9},
    {"Uman",30.2,48.7},{"Belaya Tserkov",30.1,49.8},{"Konotop",33.2,51.2},{"Sumy",34.8,50.9},{"Poltava",34.6,49.6},{"Belgorod",36.6,50.6},
    {"Izyum",37.3,49.2},{"Krivoy Rog",33.4,47.9},{"Nikolaev",32.0,47.0},{"Balta",29.6,47.9},{"Mariupol",37.5,47.1},{"Berdyansk",36.8,46.8},
    {"Millerovo",40.4,48.9},{"Kamyshin",45.4,50.1},{"Novocherkassk",40.9,47.4},{"Tikhoretsk",40.1,45.9},{"Stavropol",42.0,45.0},{"Armavir",41.1,45.0},
    // German side
    {"Memel",21.1,55.7},{"Allenstein",20.5,53.8},{"Bialystok",22.2,52.9},{"Siedlce",22.3,52.2},{"Radom",21.2,51.4},{"Czestochowa",19.1,50.8},
    {"Tarnow",21.0,50.0},{"Przemysl",22.6,49.8},{"Kosice",21.3,48.7},{"Brno",16.6,49.2},{"Kassel",10.8,51.3},{"Nuremberg",11.4,49.5},
    {"Rostock",12.2,54.0},{"Koslin",16.2,54.2},{"Gorlitz",15.0,51.2},{"Linz",14.2,48.2},{"Szeged",20.1,46.3},{"Oradea",22.0,47.1},
    {"Brasov",25.6,45.7},{"Craiova",23.8,44.3},{"Suceava",26.2,47.6},{"Galati",27.6,45.8},{"Sarajevo",18.4,43.9},{"Sofia",23.3,42.7},{"Turku",22.3,60.5}};

  // the small map: fewer districts, towns and rail stations
  static final Object[][] HUBS_SMALL={
    {"Berlin",G,13.4,52.5,"MTTAL"},{"Moscow",R,37.6,55.75,"MTTARBL"},
    {"Hamburg",G,11.0,53.8,"S"},{"Breslau",G,17.0,51.0,"MB"},{"Leipzig",G,12.4,51.3,"ATL"},{"Konigsberg",G,20.6,54.6,"XB"},
    {"Danzig",G,18.5,54.2,"S"},{"Warsaw",G,21.0,52.2,"MBFL"},{"Krakow",G,19.9,50.0,"BR"},{"Prague",G,14.4,50.1,"TLK"},{"Vienna",G,16.4,48.2,"MAFL"},
    {"Budapest",G,19.3,47.3,"MB"},{"Bucharest",G,26.1,44.7,"MBF"},{"Ploiesti",G,25.6,45.3,"OOO"},{"Silesia",G,18.2,50.3,"RK"},{"Leuna",G,11.7,50.6,"OOK"},
    {"Helsinki",G,24.9,60.6,"B"},{"Lublin",G,22.2,51.2,"F"},{"Iasi",G,27.0,47.0,"BF"},
    {"Leningrad",R,30.6,59.5,"MTBSFL"},{"Kiev",R,30.9,50.4,"MBRF"},{"Kharkov",R,36.3,50.0,"TAFL"},{"Gorky",R,43.6,56.0,"TLK"},
    {"Stalingrad",R,43.8,48.9,"MTB"},{"Minsk",R,27.8,53.8,"MBF"},{"Smolensk",R,32.6,54.8,"XB"},{"Riga",R,24.5,56.5,"MS"},
    {"Vilnius",R,25.3,54.7,"B"},{"Lvov",R,24.6,49.8,"MF"},{"Brest",R,24.3,52.1,"X"},{"Odessa",R,30.8,46.9,"MS"},
    {"Sevastopol",R,33.8,44.9,"XS"},{"Dnepropetrovsk",R,35.6,48.3,"BRK"},{"Rostov",R,39.9,47.6,"MB"},{"Voronezh",R,39.6,51.7,"MF"},
    {"Kuibyshev",R,47.6,53.0,"MAKL"},{"Yaroslavl",R,40.2,57.9,"B"},{"Tula",R,37.6,54.0,"RK"},{"Kazan",R,47.6,55.4,"AL"},{"Saratov",R,45.0,51.6,"MF"},
    {"Maikop",R,40.3,44.8,"OO"},{"Grozny",R,45.4,43.7,"OOO"},{"Tallinn",R,24.8,59.3,"B"},{"Novgorod",R,31.3,58.4,"M"},
    {"Pskov",R,28.4,57.8,"F"},{"Gomel",R,31.2,52.4,"F"},{"Orel",R,36.2,52.9,"F"},{"Melitopol",R,35.3,46.9,"F"},
    {"Kustrin",G,15.4,52.6,"J"},{"Kutno",G,19.3,52.2,"J"},{"Baranovichi",R,26.0,53.1,"J"},{"Orsha",R,30.0,54.5,"J"},{"Bakhmach",R,32.8,51.2,"J"}};
  static final Object[][] TOWNS_SMALL={
    {"Narva",28.2,59.4},{"Vyborg",28.7,60.7},{"Liepaja",21.0,56.5},{"Vitebsk",30.2,55.2},{"Rzhev",34.3,56.3},{"Vladimir",40.4,56.1},
    {"Kaluga",36.3,54.5},{"Mozyr",29.3,52.0},{"Kovel",24.7,51.2},{"Uman",30.2,48.7},{"Poltava",34.6,49.6},{"Mariupol",37.5,47.1},
    {"Millerovo",40.4,48.9},{"Penza",45.0,53.2},{"Stavropol",42.0,45.0},{"Tikhvin",33.5,59.6},{"Koslin",16.2,54.2},{"Nuremberg",11.4,49.5},
    {"Debrecen",21.5,47.6},{"Belgrade",20.6,44.3},{"Memel",21.1,55.7}};

  static String typeName(char c){switch(c){case 'V':return "Small Town";case 'B':return "Barracks District";case 'T':return "Tank Works";case 'A':return "Aircraft Works";case 'R':return "Arsenal";
    case 'S':return "Shipyard";case 'F':return "Airfield";case 'O':return "Oil Field";case 'M':return "Town District";case 'X':return "Fortress District";case 'L':return "Laboratory";case 'K':return "Ammunition Works";case 'J':return "Rail Station";default:return "Bridge";}}
  static String shortName(char c){switch(c){case 'B':return "Barracks";case 'T':return "Tank Works";case 'A':return "Air Works";case 'R':return "Arsenal";
    case 'S':return "Shipyard";case 'F':return "Airfield";case 'O':return "Oil";case 'M':return "Town";case 'X':return "Fortress";case 'L':return "Laboratory";case 'K':return "Ammunition";case 'J':return "Station";default:return "Bridge";}}

  // historic crossings: name, longitude, latitude
  static final Object[][] BRIDGES={
    {"Torun",18.7,52.9},{"Warsaw",21.0,52.3},{"Sandomierz",21.7,50.7},{"Deblin",21.5,51.6},{"Frankfurt Oder",14.6,52.4},{"Oppeln",17.8,50.6},
    {"Kaunas",23.9,54.9},{"Grodno",23.9,53.7},{"Tilsit",22.0,55.1},{"Daugavpils",26.5,55.9},{"Polotsk",28.8,55.4},{"Jekabpils",25.4,56.6},
    {"Orsha",30.4,54.5},{"Mogilev",30.3,53.9},{"Rogachev",30.2,53.0},{"Kiev",30.5,50.45},{"Kremenchug",33.4,49.1},{"Dnepropetrovsk",35.0,48.45},
    {"Zaporizhia",35.1,47.8},{"Kherson",32.6,46.65},{"Cherkasy",32.1,49.4},{"Mogilev Podolsk",27.8,48.4},{"Tiraspol",29.6,46.9},
    {"Galati",28.0,45.4},{"Giurgiu",25.9,43.9},{"Belgrade",20.5,44.8},{"Budapest",19.0,47.5},{"Linz",15.0,48.1},
    {"Voronezh",39.2,51.7},{"Liski",39.6,50.9},{"Kalach",43.3,48.8},{"Rostov",39.7,47.2},{"Kletskaya",43.0,49.4},
    {"Kalinin",35.9,56.85},{"Rybinsk",38.8,58.0},{"Yaroslavl",40.0,57.6},{"Gorky",44.0,56.35},{"Kazan",48.3,55.5},{"Kuibyshev",48.3,53.2},{"Saratov",46.0,51.5},{"Stalingrad",44.6,48.7}};

  static boolean land(Tile t){return !water(t)&&!bt(t).equals("Mountain");}
  static List<Tile> nb(Tile t){List<Tile> l=new ArrayList<>();var i=t.getNeighbors().iterator();while(i.hasNext())l.add(i.next());return l;}

  static Set<Tile> riverTiles=new HashSet<>();
  // on the small map only the great rivers are water; Bug, Neman, Daugava and Dniester become small (crossable) ones
  static final Set<Integer> EDGE_ON_SMALL=Set.of(4,5,6,7);
  static final Set<String> NO_BRIDGE_ON_SMALL=Set.of("Kaunas","Grodno","Tilsit","Daugavpils","Polotsk","Jekabpils","Mogilev Podolsk","Tiraspol");
  static void carveRivers(){
    for(int r=0;r<RIVERS.length;r++){ if(SMALL&&EDGE_ON_SMALL.contains(r))continue; double[][] l=RIVERS[r]; Tile last=null; List<Tile> path=new ArrayList<>();
      for(int i=0;i+1<l.length;i++) for(int k=0;k<=200;k++){ Tile t=near(l[i][0]+(l[i+1][0]-l[i][0])*k/200.0,l[i][1]+(l[i+1][1]-l[i][1])*k/200.0);
        if(t==last)continue;
        if(last!=null&&!nb(last).contains(t)) for(Tile m:nb(last)) if(nb(m).contains(t)){path.add(m);break;}
        path.add(t); last=t; }
      // on the coarse map, cut corners and dead ends so a river is never more than one tile wide
      if(SMALL) for(boolean cut=true;cut;){cut=false; for(int i=1;i+1<path.size();i++){Tile p=path.get(i-1),n=path.get(i+1);
          if(p==n||p==path.get(i)){path.remove(i);path.remove(p==n?i:i-1);cut=true;break;} if(nb(p).contains(n)){path.remove(i);cut=true;break;}}}
      for(Tile t:path) flood(t); }
    System.out.println("river water tiles="+riverTiles.size());
  }
  static void flood(Tile t){ if(!water(t)){t.removeTerrainFeatures(); terrain(t,"Coast"); riverTiles.add(t);} }

  // land areas that can be walked between
  static Map<Tile,Integer> areas(){Map<Tile,Integer> a=new HashMap<>();int id=0;for(Tile s:geo.keySet()){if(!land(s)||a.containsKey(s))continue;id++;ArrayDeque<Tile> q=new ArrayDeque<>();q.add(s);a.put(s,id);
      while(!q.isEmpty()){for(Tile o:nb(q.poll()))if(land(o)&&!a.containsKey(o)){a.put(o,id);q.add(o);}}}return a;}
  // number of separate land stretches around a river tile: 2 or more means a bridge here links two banks
  static int banks(Tile t){List<Tile> n=nb(t);List<Tile> l=new ArrayList<>();for(Tile o:n)if(land(o))l.add(o);
    int groups=0;Set<Tile> seen=new HashSet<>();for(Tile s:l){if(seen.contains(s))continue;groups++;ArrayDeque<Tile> q=new ArrayDeque<>();q.add(s);seen.add(s);
      while(!q.isEmpty()){Tile c=q.poll();for(Tile o:nb(c))if(l.contains(o)&&!seen.contains(o)){seen.add(o);q.add(o);}}}return groups;}

  public static void main(String[] args) throws Exception {
    if(args.length>0&&args[0].equals("small")){SMALL=true;W=46;H=34;}
    Object[][] hubs=SMALL?HUBS_SMALL:HUBS, towns=SMALL?TOWNS_SMALL:TOWNS;
    String mapName=SMALL?"Eastern Europe 1941 Small":"Eastern Europe 1941", gameName=SMALL?"Operation Barbarossa Small":"Operation Barbarossa";
    UncivGame game=new UncivGame(true); UncivGame.Companion.setCurrent(game);
    GameSettings s=new GameSettings(); s.setShowTutorials(false); s.setTurnsBetweenAutosaves(100000); game.setSettings(s);
    RulesetCache.INSTANCE.loadRulesets(true,false);
    rules=RulesetCache.INSTANCE.get("Operation Barbarossa");
    buildMap();
    carveRivers();
    for(Tile t:geo.keySet()) if(water(t)){boolean coast=riverTiles.contains(t); for(Tile o:nb(t)) if(!water(o)) coast=true; terrain(t,coast?"Coast":"Ocean");}

    // bridges: a single land tile interrupting the river
    List<Object[]> plan=new ArrayList<>();           // {tile, name, side, type}
    List<Tile> taken=new ArrayList<>();
    for(Object[] b:BRIDGES){ if(SMALL&&NO_BRIDGE_ON_SMALL.contains(b[0]))continue; Tile best=null;double bd=1.6;
      for(Tile t:riverTiles){ if(!water(t)||banks(t)<2) continue; double d=Math.hypot((geo.get(t)[0]-(double)b[1])*.6,geo.get(t)[1]-(double)b[2]);
        boolean close=false; for(Tile o:taken) if(o.aerialDistanceTo(t)<3) close=true;
        if(!close&&d<bd){bd=d;best=t;}}
      if(best==null){System.out.println("no bridge site for "+b[0]);continue;}
      terrain(best,"Plains"); taken.add(best); plan.add(new Object[]{best,b[0]+" Bridge",side(geo.get(best)[0],geo.get(best)[1]),'G'});}

    // districts of each hub, two tiles apart so their borders touch
    for(Object[] h:hubs){ String d=(String)h[4]; double lon=(double)h[2],lat=(double)h[3]; List<Tile> own=new ArrayList<>();
      for(int i=0;i<d.length();i++){ char c=d.charAt(i); Tile best=null;double bd=1e9;
        // the first district keeps its distance from other places; the rest must touch the block
        for(Tile t:geo.keySet()){ if(!land(t)||taken.contains(t)) continue; double dist=Math.hypot((geo.get(t)[0]-lon)*.6,geo.get(t)[1]-lat);
          if(!h[1].equals(side(geo.get(t)[0],geo.get(t)[1]))) continue;
          int touching=0; for(Tile o:own) if(o.aerialDistanceTo(t)==1) touching++;
          if(i>0&&touching==0) continue;
          boolean close=false; for(Tile o:taken) if(!own.contains(o)&&o.aerialDistanceTo(t)<2) close=true; if(close)continue;
          if(c=='S'){boolean sea=false; for(Tile o:nb(t)) if(water(o))sea=true; if(!sea) dist+=.8;}
          dist-=.35*touching;                              // prefer filling gaps over long arms
          if(dist<bd){bd=dist;best=t;}}
        if(best==null){System.out.println("no room for a district of "+h[0]+": "+c);continue;}
        best.removeTerrainFeatures(); if(!bt(best).equals("Plains")) terrain(best,"Plains"); best.setTerrainTransients(); taken.add(best);
        String name= i==0&&(h[0].equals("Berlin")||h[0].equals("Moscow"))?(String)h[0]:h[0]+" "+shortName(c);
        String base=name; int k=2; while(true){boolean dup=false; for(Object[] p:plan) if(p[1].equals(name))dup=true; if(!dup)break; name=base+" "+(k++);}
        plan.add(new Object[]{best,name,h[1],c}); own.add(best);
      }}

    for(Object[] w:towns){ double lon=(double)w[1],lat=(double)w[2]; String own=side(lon,lat); if(own==null){System.out.println("town outside the war: "+w[0]);continue;} Tile best=null;double bd=SMALL?1.6:.9;
      for(Tile t:geo.keySet()){ if(!land(t)) continue; double dist=Math.hypot((geo.get(t)[0]-lon)*.6,geo.get(t)[1]-lat); if(dist>=bd)continue;
        if(!own.equals(side(geo.get(t)[0],geo.get(t)[1]))) continue;
        boolean close=false; for(Tile o:taken) if(o.aerialDistanceTo(t)<2) close=true; if(close)continue;
        bd=dist;best=t;}
      if(best==null){System.out.println("no room for town "+w[0]);continue;}
      best.removeTerrainFeatures(); if(!bt(best).equals("Plains")) terrain(best,"Plains"); best.setTerrainTransients(); taken.add(best);
      plan.add(new Object[]{best,w[0],own,'V'});}

    // add bridges until both capitals and every city can be reached on foot
    while(true){ Map<Tile,Integer> a=areas(); int main=a.get((Tile)find(plan,"Berlin")[0]); Set<Integer> need=new HashSet<>();
      for(Object[] p:plan) if(a.get((Tile)p[0])!=main) need.add(a.get((Tile)p[0]));
      if(need.isEmpty()) break;
      Tile fix=null; for(Tile t:riverTiles){ if(!water(t))continue; boolean m=false,o=false; for(Tile n:nb(t)) if(land(n)){ if(a.get(n)==main)m=true; else o=true;} if(m&&o){fix=t;break;} }
      if(fix==null){System.out.println("unreachable areas left: "+need.size()); for(Object[] p:plan) if(a.get((Tile)p[0])!=main) System.out.println("  "+p[1]); break;}
      terrain(fix,"Plains"); taken.add(fix); String nm="Crossing "+taken.size()+" Bridge"; plan.add(new Object[]{fix,nm,side(geo.get(fix)[0],geo.get(fix)[1]),'G'}); System.out.println("extra bridge near "+geo.get(fix)[0]+" "+geo.get(fix)[1]); }

    minorRivers();
    map.addStartingLocation(G,(Tile)find(plan,"Berlin")[0],TileMap.StartingLocation.Usage.Player); map.addStartingLocation(R,(Tile)find(plan,"Moscow")[0],TileMap.StartingLocation.Usage.Player);
    map.setDescription("Operation Barbarossa - Eastern Europe, 1941");
    new java.io.File("out/maps").mkdirs();
    FileHandle mapFile=new FileHandle("out/maps/"+mapName);
    MapParameters mp=map.getMapParameters(); mp.setName(mapName); mp.setShape("Rectangular"); mp.setType("Custom");
    mp.setMapSize(new MapSize(W,H)); mp.setBaseRuleset("Operation Barbarossa");
    mapFile.writeString(MapSaver.INSTANCE.mapToSavedString(map),false,"UTF-8");

    GameParameters gp=new GameParameters();
    gp.setDifficulty("Prince"); gp.setBaseRuleset("Operation Barbarossa"); gp.setNumberOfCityStates(0); gp.setMinNumberOfCityStates(0); gp.setMaxNumberOfCityStates(0);
    gp.setNoBarbarians(true); gp.setNoCityRazing(true); gp.setNuclearWeaponsEnabled(false); gp.setMaxTurns(1500); gp.setStartingEra("Ancient era");
    gp.setVictoryTypes(new ArrayList<>(List.of("Domination")));
    ArrayList<Player> players=new ArrayList<>(); players.add(new Player(G,PlayerType.Human,"")); players.add(new Player(R,PlayerType.AI,"")); gp.setPlayers(players);
    GameSetupInfo info=new GameSetupInfo(gp,mp); info.setMapFile(mapFile);
    GameInfo gi=GameStarter.Companion.startNewGame(info);
    TileMap tm=gi.getTileMap();
    Map<Tile,double[]> old=geo; geo=new LinkedHashMap<>(); map=tm; Map<Tile,Tile> same=new HashMap<>();
    for(var e:old.entrySet()){Tile n=tm.get(e.getKey().getPosition()); same.put(e.getKey(),n); geo.put(n,e.getValue());}
    for(Object[] p:plan)p[0]=same.get((Tile)p[0]);

    Civilization de=gi.getCivilization(G), su=gi.getCivilization(R);
    for(Civilization c:new Civilization[]{de,su}){
      for(MapUnit u:new ArrayList<>(toList(c.getUnits().getCivUnits()))) u.destroy(true);
      for(var tech:rules.getTechnologies().values()) if(tech.getColumn().getColumnNumber()<=13 && !c.getTech().isResearched(tech.getName())) c.getTech().addTechnology(tech.getName(),false);
    }
    Map<String,City> cities=new LinkedHashMap<>(); Map<City,Character> kind=new HashMap<>();
    plan.sort((a,b)->Boolean.compare(!(a[1].equals("Berlin")||a[1].equals("Moscow")),!(b[1].equals("Berlin")||b[1].equals("Moscow"))));
    for(Object[] p:plan){
      Civilization c=G.equals(p[2])?de:su; City city=c.addCity(((Tile)p[0]).getPosition(),null); city.setName((String)p[1]);
      city.getPopulation().setPopulation(1); cities.put((String)p[1],city); kind.put(city,(char)p[3]);
      city.getCityConstructions().addBuilding(typeName((char)p[3]));
      if(SMALL&&(char)p[3]=='L') city.getCityConstructions().addBuilding("Research Institute");
    }
    // front line: land near a city belongs to the side that held it in June 1941
    for(Tile t:geo.keySet()){
      if(t.isCityCenter())continue; String own=side(geo.get(t)[0],geo.get(t)[1]);
      City best=null;int bd=99; for(City c:cities.values()) if(c.getCiv().getCivID().equals(own)){int d=c.getCenterTile().aerialDistanceTo(t); if(d<bd){bd=d;best=c;}}
      City cur=t.getCity();
      if(best!=null&&bd<=(water(t)?1:5)) best.getExpansion().takeOwnership(t);
      else if(cur!=null) cur.getExpansion().relinquishOwnership(t);
    }
    for(Tile t:geo.keySet()) if(t.getOwner()!=null&&land(t)&&!t.isCityCenter()){ List<String> f=t.getTerrainFeatures();
      if(f.isEmpty()&&(bt(t).equals("Grassland")||bt(t).equals("Plains"))&&hash(t.getPosition().getX(),t.getPosition().getY())<.35) t.setImprovementBasic("Farm"); }

    // every city joins the road net of its side; main lines get railways
    for(Civilization c:new Civilization[]{de,su}){ List<City> done=new ArrayList<>(); done.add(cities.get(c==de?"Berlin":"Moscow"));
      List<City> todo=new ArrayList<>(); for(City x:cities.values()) if(x.getCiv()==c&&x!=done.get(0))todo.add(x);
      while(!todo.isEmpty()){City a=null,b=null;int bd=999; for(City x:todo)for(City y:done){int d=x.getCenterTile().aerialDistanceTo(y.getCenterTile()); if(d<bd){bd=d;a=x;b=y;}}
        line(cities,new String[]{b.getName(),a.getName()},RoadStatus.Road); todo.remove(a); done.add(a);}}
    line(cities,new String[]{"Berlin","Kustrin Station","Posen Town","Kutno Station","Warsaw Town","Brest Fortress","Baranovichi Station","Minsk Town","Orsha Station","Smolensk Fortress","Vyazma Station","Moscow"},RoadStatus.Railroad);
    line(cities,new String[]{"Berlin","Leipzig Town","Prague Town","Vienna Town","Budapest Town","Bucharest Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Kustrin Station","Breslau Town","Katowice Station","Krakow Town","Lvov Town","Shepetovka Station","Kiev Town","Bakhmach Station","Tula Arsenal","Moscow"},RoadStatus.Railroad);
    line(cities,new String[]{"Katowice Station","Kutno Station"},RoadStatus.Railroad);
    line(cities,new String[]{"Baranovichi Station","Shepetovka Station"},RoadStatus.Railroad);
    line(cities,new String[]{"Orsha Station","Kiev Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Moscow","Bologoye Station","Leningrad Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Bologoye Station","Orsha Station"},RoadStatus.Railroad);
    line(cities,new String[]{"Bakhmach Station","Kharkov Town","Lozovaya Station","Stalino Town","Rostov Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Lozovaya Station","Dnepropetrovsk Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Tula Arsenal","Michurinsk Station","Liski Station","Rostov Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Michurinsk Station","Penza Town","Kuibyshev Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Liski Station","Stalingrad Town"},RoadStatus.Railroad);
    line(cities,new String[]{"Vyazma Station","Tula Arsenal"},RoadStatus.Railroad);
    line(cities,new String[]{"Moscow","Gorky Town","Kazan Town"},RoadStatus.Railroad);
    de.getDiplomacyFunctions().makeCivilizationsMeet(su,false);
    de.getDiplomacyManager(su).declareWar(new com.unciv.logic.civilization.diplomacy.DeclareWarReason(com.unciv.logic.civilization.diplomacy.WarType.DirectWar,null));

    // ----- armies, spread along the front from the Baltic to the Black Sea -----
    String[] ger={"Panzer","Panzer","Motorized Infantry","Infantry","Infantry","Infantry","Artillery","Anti-Tank Gun"};
    String[] sov={"Motorized Infantry","Great War Infantry","Great War Infantry","Infantry","Tank","Great War Infantry","Artillery","Anti-Tank Gun"};
    front(de,ger,SMALL?30:72,-0.5,-2.2); front(su,sov,SMALL?27:64,0.7,2.4);
    reserve(su,cities,kind,"Infantry",'B',SMALL?9:22); reserve(su,cities,kind,"Tank",'T',SMALL?3:6);
    if(SMALL){
      army(de,"Infantry",27.3,45.8); army(de,"Great War Infantry",27.3,45.8); army(de,"Infantry",25.5,60.9); army(su,"Great War Infantry",29.4,59.6);
      army(de,"Destroyer",19.0,55.5); army(de,"Submarine",17.0,56.0); army(su,"Destroyer",22.0,58.8); army(su,"Submarine",32.0,43.5); army(su,"Battleship",33.0,43.8);
      army(de,"Worker",20.0,52.5,26.0,45.5); army(su,"Worker",31.0,52.0,36.0,52.5);
      army(de,"Great General",22.0,52.3);
      marshal(de,"von Leeb",20.5,54.8); marshal(de,"von Bock",20.8,52.3); marshal(de,"von Rundstedt",21.8,50.2);
      marshal(su,"Voroshilov",27.5,56.8); marshal(su,"Timoshenko",28.5,53.8); marshal(su,"Budyonny",29.0,49.8);
      army(de,"Medical Truck",21.5,54.0,21.8,51.0); army(su,"Medical Truck",25.0,54.5,25.5,50.0);
      planes(de,cities,kind,5,4); planes(su,cities,kind,5,3);
    } else {
    for(String n:new String[]{"Infantry","Infantry","Great War Infantry"}) army(de,n,27.3,45.8);
    army(de,"Infantry",24.0,60.9,25.5,60.9,27.0,60.9); army(su,"Great War Infantry",28.8,60.0,30.0,60.8,29.4,59.6);
    army(de,"Destroyer",19.0,55.5,18.0,55.3,20.0,56.0); army(de,"Submarine",17.0,56.0);
    army(su,"Destroyer",22.0,58.8,31.5,44.0); army(su,"Submarine",32.0,43.5); army(su,"Battleship",33.0,43.8);
    army(de,"Worker",20.0,52.5,19.5,50.5,21.0,54.5,26.0,45.5); army(su,"Worker",31.0,52.0,36.0,52.5,40.0,55.0,27.0,54.0);
    army(de,"Great General",22.0,52.3,21.5,50.5);
    marshal(de,"von Leeb",20.5,54.8); marshal(de,"von Bock",20.8,52.3); marshal(de,"von Rundstedt",21.8,50.2);
    marshal(su,"Voroshilov",27.5,56.8); marshal(su,"Timoshenko",28.5,53.8); marshal(su,"Budyonny",29.0,49.8);
    army(de,"Medical Truck",21.5,54.0,21.8,52.5,21.8,51.0,27.0,46.0); army(su,"Medical Truck",25.0,54.5,25.5,52.5,25.5,50.0,29.5,47.5);
    planes(de,cities,kind,8,8); planes(su,cities,kind,9,6);
    }
    promote(de,su);
    de.addGold(3000); su.addGold(5000);
    var oil=rules.getTileResources().get("Oil"); de.gainStockpiledResource(oil,30); su.gainStockpiledResource(oil,60);
    var ammo=rules.getTileResources().get("Ammunition"); de.gainStockpiledResource(ammo,40); su.gainStockpiledResource(ammo,40);
    for(City c:cities.values()){ c.getCityConstructions().chooseNextConstruction();
      // places that make no units start on "Gold", so the game never asks what they should build
      if("BTARS".indexOf(kind.get(c))<0){ var q=c.getCityConstructions(); q.getConstructionQueue().clear(); q.getConstructionQueue().add("Gold"); q.setCurrentConstructionIsUserSet(true); } }
    for(Tile t:geo.keySet()){t.setExplored(de,true,null);t.setExplored(su,true,null);}
    for(Civilization c:new Civilization[]{de,su}){c.getPopupAlerts().clear(); c.getNotifications().clear();}
    System.out.println("cities="+cities.size());
    for(Civilization c:new Civilization[]{de,su}){List<Tile> f=new ArrayList<>();for(City x:cities.values())if(x.getCiv()==c&&kind.get(x)=='F')f.add(x.getCenterTile());
      int all=0,in=0;for(Tile t:geo.keySet()){if(t.getOwner()!=c||!land(t))continue;all++;for(Tile a:f)if(a.aerialDistanceTo(t)<=8){in++;break;}}
      System.out.println(c.getCivID()+" airfields="+f.size()+" land covered="+(100*in/all)+"%");}
    var cat=com.unciv.logic.civilization.Notification.NotificationCategory.War;
    de.addNotification("22 June 1941: Operation Barbarossa begins. You are at war with the Soviet Union.",cat,"OtherIcons/Pillage");
    de.addNotification("Goal: capture Moscow. Do not lose Berlin.",cat,"OtherIcons/Pillage");
    gi.setCurrentPlayer(G); gi.setCurrentPlayerCiv(de);
    { int t=0; while(t<1500){ gi.setTurns(t); if(gi.getYear(0)>=1941) break; t++; } System.out.println("turn="+gi.getTurns()+" year="+gi.getYear(0)); }
    for(Civilization c:gi.getCivilizations()) for(MapUnit u:toList(c.getUnits().getCivUnits())){u.updateVisibleTiles(true,null); u.setCurrentMovement((float)u.getMaxMovement(false));}
   
    for(Civilization c:new Civilization[]{de,su}){c.updateStatsForNextTurn(); System.out.println(c.getCivID()+" cities="+c.getCities().size()+" units="+toList(c.getUnits().getCivUnits()).size()+" happiness="+c.getHappiness()+" gold/turn="+c.getStats().getStatsForNextTurn().getGold()+" supply="+c.getStats().getUnitSupply()+" deficit="+c.getStats().getUnitSupplyDeficit()+" oil="+c.getCivResourcesByName().get("Oil")+" war="+c.isAtWarWith(c==de?su:de));}
    new java.io.File("out/scenarios").mkdirs();
    new FileHandle("out/scenarios/"+gameName).writeString(UncivFiles.Companion.gameInfoToString(gi,true,false),false,"UTF-8");
    StringBuilder sb=new StringBuilder();
    for(Tile t:geo.keySet()){MapUnit u=t.getMilitaryUnit(); sb.append(String.join(";",""+HexMath.INSTANCE.getColumn(t.getPosition()),""+(t.getPosition().getX()+t.getPosition().getY()),bt(t),String.join(",",t.getTerrainFeatures()),""+(t.getOwner()==null?"":t.getOwner().getCivID()),t.isCityCenter()?t.getCity().getName():"",u==null?"":u.getOwner()+":"+u.getName(), t.getRoadStatus().name(), rivers(t))).append("\n");}
    new FileHandle(SMALL?"out/tiles-small.csv":"out/tiles.csv").writeString(sb.toString(),false,"UTF-8");
    System.exit(0);
  }
  static String rivers(Tile t){List<String> l=new ArrayList<>();for(Tile o:nb(t)) if(t.isConnectedByRiver(o)) l.add(HexMath.INSTANCE.getColumn(o.getPosition())+":"+(o.getPosition().getX()+o.getPosition().getY()));return String.join(",",l);}
  static <T> List<T> toList(kotlin.sequences.Sequence<T> s){List<T> l=new ArrayList<>();var i=s.iterator();while(i.hasNext())l.add(i.next());return l;}
  static Object[] find(List<Object[]> plan,String n){for(Object[] p:plan)if(p[1].equals(n))return p;throw new RuntimeException("no city "+n);}
  static double borderX(double y){ for(double x=18;x<34;x+=.05) if(R.equals(side(x,y))) return x; return 30; }
  static void front(Civilization c,String[] mix,int n,double from,double to){
    for(int i=0;i<n;i++){ double y=45.6+(55.6-45.6)*((i*7)%n+.5)/n; double depth=from+(to-from)*((i*5)%8)/7.0;
      army(c,mix[i%mix.length],borderX(y)+depth,y); }}
  static void reserve(Civilization c,Map<String,City> cities,Map<City,Character> kind,String unit,char at,int n){
    List<City> l=new ArrayList<>();for(City x:cities.values())if(x.getCiv()==c&&kind.get(x)==at)l.add(x);
    for(int i=0;i<n;i++) c.getUnits().placeUnitNearTile(l.get((i*7)%l.size()).getLocation(),unit);}
  static void planes(Civilization c,Map<String,City> cities,Map<City,Character> kind,int fighters,int bombers){
    List<City> l=new ArrayList<>();for(City x:cities.values())if(x.getCiv()==c&&kind.get(x)=='F')l.add(x);
    // airfields closest to the front first
    l.sort(Comparator.comparingDouble(x->Math.abs(geo.get(x.getCenterTile())[0]-23.5)));
    for(int i=0;i<fighters+bombers;i++){City x=l.get(i%Math.min(l.size(),6)); if(c.getUnits().placeUnitNearTile(x.getLocation(),i<fighters?"Fighter":"Bomber")==null) System.out.println("no room for plane at "+x.getName());}}
  // veterans: most German units start with experience, the Soviets with less
  static void promote(Civilization de,Civilization su){
    give(de,"Panzer",1.0,"Breakthrough I","Breakthrough II"); give(de,"Panzer",.4,"Open Field I");
    give(de,"Infantry",.5,"River Training I"); give(de,"Infantry",.4,"Urban Warfare I"); give(de,"Infantry",.25,"Flanking I");
    give(de,"Artillery",1.0,"Gunnery I"); give(de,"Anti-Tank Gun",1.0,"Tank Hunter I");
    give(de,"Fighter",1.0,"Dogfighter I","Dogfighter II"); give(de,"Bomber",1.0,"Ground Support I");
    give(de,"Submarine",1.0,"Fleet Action I");
    give(su,"Great War Infantry",.35,"Fortification I"); give(su,"Infantry",.5,"Fortification I"); give(su,"Infantry",.25,"Urban Warfare I");
    give(su,"Tank",.3,"Breakthrough I"); give(su,"Artillery",.6,"Gunnery I"); give(su,"Anti-Tank Gun",.5,"Fortification I");
    give(su,"Fighter",.4,"Interceptor I");
  }
  static void give(Civilization c,String unit,double share,String... promotions){
    double due=0; for(MapUnit u:toList(c.getUnits().getCivUnits())) if(u.getName().equals(unit)){ due+=share; if(due<.999)continue; due-=1;
      for(String p:promotions){ if(!rules.getUnitPromotions().containsKey(p)) throw new RuntimeException("no promotion "+p); u.getPromotions().addPromotion(p,true); }}}
  static void marshal(Civilization c,String name,double x,double y){ Tile t=null;double bd=1e9;
    for(Tile o:geo.keySet()){ if(!land(o)||o.getCivilianUnit()!=null) continue; if(o.getOwner()!=null&&o.getOwner()!=c)continue;
      double d=Math.hypot((geo.get(o)[0]-x)*.6,geo.get(o)[1]-y); if(d<bd){bd=d;t=o;}}
    MapUnit u=c.getUnits().placeUnitNearTile(t.getPosition(),"Field Marshal");
    if(u==null) System.out.println("FAILED marshal "+name); else u.setInstanceName(name); }
  static void army(Civilization c,String unit,double... p){ boolean naval=unit.equals("Destroyer")||unit.equals("Submarine")||unit.equals("Battleship");
    for(int i=0;i<p.length;i+=2){Tile t=null;double bd=1e9;
      for(Tile o:geo.keySet()){ if(naval?!bt(o).equals("Ocean")&&!bt(o).equals("Coast"):!land(o)) continue; if(o.getMilitaryUnit()!=null||o.isCityCenter()&&naval)continue;
        if(!naval&&!unit.equals("Worker")&&!unit.equals("Great General")&&!unit.equals("Medical Truck")&&o.getOwner()!=null&&o.getOwner()!=c)continue;
        double d=Math.hypot((geo.get(o)[0]-p[i])*.6,geo.get(o)[1]-p[i+1]); if(d<bd){bd=d;t=o;}}
      if(c.getUnits().placeUnitNearTile(t.getPosition(),unit)==null) System.out.println("FAILED "+unit+" "+p[i]+" "+p[i+1]);}}
  static void line(Map<String,City> m,String[] wanted,RoadStatus st){
    String[] names=wanted; if(SMALL){List<String> l=new ArrayList<>();for(String n:wanted){if(m.containsKey(n))l.add(n); else{String hub=n.split(" ")[0]; for(String k:m.keySet())if(k.startsWith(hub+" ")&&!k.endsWith("Bridge")){l.add(k);break;}}} names=l.toArray(new String[0]);}
    for(int i=0;i+1<names.length;i++){if(!m.containsKey(names[i])||!m.containsKey(names[i+1])){System.out.println("no city for road "+names[i]+" "+names[i+1]);continue;}
      Tile a=m.get(names[i]).getCenterTile(),b=m.get(names[i+1]).getCenterTile();
      Map<Tile,Tile> prev=new HashMap<>();ArrayDeque<Tile> q=new ArrayDeque<>();q.add(a);prev.put(a,a);
      while(!q.isEmpty()){Tile t=q.poll(); if(t==b)break; for(Tile o:nb(t)) if(!prev.containsKey(o)&&land(o)){prev.put(o,t);q.add(o);}}
      if(!prev.containsKey(b)){continue;}
      for(Tile t=b;;t=prev.get(t)){ if(st==RoadStatus.Railroad||t.getRoadStatus()==RoadStatus.None) t.setRoadStatus(st,t.getOwner()); if(t==a)break;}}}
}
