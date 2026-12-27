import com.unciv.UncivGame;
import com.unciv.logic.*;
import com.unciv.logic.civilization.*;
import com.unciv.logic.files.UncivFiles;
import com.unciv.models.metadata.GameSettings;
import com.unciv.models.ruleset.RulesetCache;
import com.badlogic.gdx.files.FileHandle;
import java.util.*;
public class Check {
  static void report(GameInfo gi,int i){StringBuilder b=new StringBuilder("turn "+i);
    for(Civilization c:gi.getCivilizations()){ if(c.isBarbarian())continue; int n=0;var u=c.getUnits().getCivUnits().iterator();while(u.hasNext()){u.next();n++;}
      b.append(" | "+c.getCivID()+" cities="+c.getCities().size()+" units="+n+" happy="+c.getHappiness()+" gold="+c.getGold()+" war="+c.isAtWarWith(gi.getCivilization(c.getCivID().equals("Germany")?"Russia":"Germany")));
      b.append(" capitalheld="+c.getCities().stream().map(x->x.getName()).filter(x->x.equals("Moscow")||x.equals("Berlin")).toList());}
    System.out.println(b);}
  static void rules(GameInfo gi){
    var seen=new HashSet<String>();
    for(Civilization c:gi.getCivilizations()) for(var city:c.getCities()){
      String type=city.getName().replaceAll(" \\d+$",""); type=type.substring(type.lastIndexOf(' ')+1); if(!seen.add(c.getCivID()+type))continue;
      city.getCityStats().update(city.getCityConstructions().getCurrentConstruction(),true,true,false);
      var can=new ArrayList<String>(); for(var u:gi.getRuleset().getUnits().values()) if(u.isBuildable(city.getCityConstructions())) can.add(u.getName());
      var st=city.getCityStats().getCurrentCityStats();
      System.out.println("rules "+c.getCivID()+" ["+city.getName()+"] builds="+can+" food="+st.getFood()+" prod="+st.getProduction()+" gold="+st.getGold());}
    int swim=0,land=0; for(Civilization c:gi.getCivilizations()){var it=c.getUnits().getCivUnits().iterator(); while(it.hasNext()){var u=it.next(); if(u.getBaseUnit().isWaterUnit()||u.getBaseUnit().isAirUnit())continue; land++;
        var n=u.getTile().getNeighbors().iterator(); while(n.hasNext()){var t=n.next(); if(t.isWater()&&u.getMovement().canPassThrough(t,false))swim++;}}}
    System.out.println("rules land units="+land+" water tiles they can enter="+swim);
  }
  public static void main(String[] a) throws Exception {
    UncivGame game=new UncivGame(true); UncivGame.Companion.setCurrent(game);
    GameSettings s=new GameSettings(); s.setShowTutorials(false); s.setTurnsBetweenAutosaves(100000); game.setSettings(s);
    System.out.println("mod errors: "+RulesetCache.INSTANCE.loadRulesets(true,false));
    String data=new FileHandle(a[0]).readString("UTF-8");
    for(int run=0;run<Integer.parseInt(a[1]);run++){
      GameInfo gi=UncivFiles.Companion.gameInfoFromString(data);
      gi.setGameId(UUID.randomUUID().toString());
      var pre=com.unciv.logic.files.FileConversions.INSTANCE.readJson(new FileHandle(a[0]),GameInfoPreview.class);
      for(Civilization c:gi.getCivilizations()) c.setPlayerType(PlayerType.AI);
      for(var p:pre.getGameParameters().getPlayers()){ System.out.println("new game screen: "+p.getChosenCiv()+" "+p.getPlayerType()); gi.getCivilization(p.getChosenCiv()).setPlayerType(p.getPlayerType()); }
      game.setGameInfo(gi);
      report(gi,0); rules(gi); long worst=0;
      for(int i=1;i<=25;i++){ long t0=System.currentTimeMillis(); gi.nextTurn(null,false); long ms=System.currentTimeMillis()-t0; if(ms>worst)worst=ms;
        if(i%5==0) report(gi,i);
        if(gi.getVictoryData()!=null||gi.getCivilization("Germany").isDefeated()||gi.getCivilization("Russia").isDefeated()){report(gi,i);break;}}
      var back=UncivFiles.Companion.gameInfoFromString(UncivFiles.Companion.gameInfoToString(gi,true,false)); System.out.println("save and reload ok at turn "+back.getTurns()+", slowest turn ms="+worst);
    }
    System.out.println("FINISHED without exceptions");
    System.exit(0);
  }
}
