package member2account;

import member1backend.Json;
import org.json.JSONArray;
import org.json.JSONObject;

/** Only the offline store uses these simulated deposits. Credit is derived from unique containers. */
public final class ShowcaseEco {
  private ShowcaseEco() {}
  public static final int OPENING=100;
  public enum Kind {
    SAUCE("Glass sauce bottle",10), PICKLE("Glass pickle jar",15),
    BOX("Reusable food box",20), MILK("Glass milk bottle",10);
    public final String label;
    public final int deposit;
    Kind(String label,int deposit){this.label=label;this.deposit=deposit;}
  }
  static void restore(JSONObject state,JSONObject saved){
    JSONArray rows=new JSONArray();
    for(Kind k:Kind.values()){
      JSONObject old=Json.find(saved,"eco_demo","id",k.name());
      String status=old.optString("status","ISSUED");
      if(!"RETURN_REQUESTED".equals(status)&&!"CREDITED".equals(status))status="ISSUED";
      rows.put(Json.obj("id",k.name(),"label",k.label,"deposit",k.deposit,"status",status,
          "credited_at",old.optLong("credited_at")));
    }
    Json.put(state,"eco_demo",rows);
  }
  public static int balance(JSONObject state){
    int value=OPENING;
    for(Kind k:Kind.values())
      if("CREDITED".equals(Json.find(state,"eco_demo","id",k.name()).optString("status")))value+=k.deposit;
    return value;
  }
  static void change(JSONObject state,String id,boolean confirm){
    JSONObject row=Json.find(state,"eco_demo","id",id);
    if(!(confirm?"RETURN_REQUESTED":"ISSUED").equals(row.optString("status")))
      throw new IllegalArgumentException("Return status has changed. Reopen Eco Wallet.");
    Json.put(row,"status",confirm?"CREDITED":"RETURN_REQUESTED");
    if(confirm)Json.put(row,"credited_at",System.currentTimeMillis());
  }
}
