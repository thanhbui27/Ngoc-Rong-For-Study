#if UNITY_EDITOR
using System;
using System.IO;
using System.Collections.Generic;
using System.Security.Cryptography;
using UnityEditor;
using UnityEngine;
using Assets.src.e;

// Optional editor-only production-catalog smoke test. Reads a one-use login file;
// draws isolated preview characters and never changes the real inventory/player.
[InitializeOnLoad]
public static class ExhaustiveVisualCatalogCheck
{
    [Serializable] public class Login { public string username,password; }
    [Serializable] public class Icon { public int id; public string sha256; }
    [Serializable] public class Entry {
        public int id,type,gender,icon,part,bag,effect;
        public string name,category; public bool ready;
        public int[] slots,frames,mountCounts,follow;
    }
    [Serializable] public class Plan { public Entry[] items,inventory; public Icon[] icons; }
    [Serializable] public class Result { public int id,drawCalls;public bool ready;public List<int> nativePoses=new List<int>();public List<int> nativeDirections=new List<int>();public List<int> backRunFrames=new List<int>();public List<int> effectFrames=new List<int>();public List<string> errors=new List<string>(); }
    [Serializable] public class Report { public bool completed,equipmentUnchanged;public int checkedImages,inventoryTemplatesChecked;public List<string> imageErrors=new List<string>();public List<Result> items=new List<Result>(); }
    public static readonly string Folder=Path.Combine(Path.GetTempPath(),"nro-exhaustive-visuals");
    public static Plan plan; public static Report report=new Report();
    public static int page,cycle;public static bool drawing,done;
    private static bool sent,initialized,captured;private static double next,started,lastStatus;
    private static Dictionary<int,Icon> expected=new Dictionary<int,Icon>();
    private static HashSet<int> validated=new HashSet<int>();
    private static Dictionary<int,double> requested=new Dictionary<int,double>();
    private static Dictionary<int,Char> actors=new Dictionary<int,Char>();
    private static List<int> pending=new List<int>();
    private static int[] equipped;private static int oldHead,oldBody,oldLeg,oldBag;

    private const int PageSize=24;
    static ExhaustiveVisualCatalogCheck(){EditorApplication.update+=Tick;}
    private static void Status(string note){
        if(EditorApplication.timeSinceStartup-lastStatus<0.5)return;lastStatus=EditorApplication.timeSinceStartup;
        Directory.CreateDirectory(Folder);
        File.WriteAllText(Path.Combine(Folder,"status.json"),"{\"page\":"+page+",\"totalPages\":"+(plan==null?0:(plan.items.Length+PageSize-1)/PageSize)+",\"cycle\":"+cycle+",\"validatedImages\":"+validated.Count+",\"note\":\""+note.Replace("\"","'")+"\"}");
    }
    private static void Tick(){
        if(done||!EditorApplication.isPlaying||EditorApplication.timeSinceStartup<next)return;
        if(!sent&&!File.Exists(Path.Combine(Folder,"login.json")))return;
        // OnHideUnity pauses FixedUpdate when the Editor is minimized, which can
        // leave teleport packet processing locked during a background audit.
        Application.runInBackground=true;
        if(Time.timeScale==0f)Time.timeScale=1f;
        next=EditorApplication.timeSinceStartup+0.1;
        try{Run();}catch(Exception e){Status(e.GetType().Name+": "+e.Message);Finish(false);Debug.LogException(e);}
    }
    private static void Run(){
        if(GameCanvas.instance==null||!ServerListScreen.loadScreen)return;
        string request=Path.Combine(Folder,"login.json");
        if(GameMidlet.IP!="103.116.52.124"||GameMidlet.PORT!=14445){
            if(!sent&&File.Exists(request)){
                if(Session_ME.connected)Session_ME.gI().close();
                GameMidlet.IP="103.116.52.124";GameMidlet.PORT=14445;
            }
            return;
        }
        if(!sent){
            if(!File.Exists(request))return;
            if(!Session_ME.connected){GameCanvas.connect();return;}
            Login login=JsonUtility.FromJson<Login>(File.ReadAllText(request));
            if(GameCanvas.loginScr==null)GameCanvas.loginScr=new LoginScr();
            Service.gI().setClientType();Service.gI().login(login.username,login.password,GameMidlet.VERSION,0);
            login.password=null;File.Delete(request);sent=true;return;
        }
        if(LoginScr.isUpdateAll&&!LoginScr.isUpdateData&&!LoginScr.isUpdateMap&&!LoginScr.isUpdateSkill&&!LoginScr.isUpdateItem){LoginScr.isUpdateAll=false;Service.gI().finishUpdate();}
        if(!(GameCanvas.currentScreen is GameScr)||Char.myCharz().charID<=0)return;
        if(!initialized){
            plan=JsonUtility.FromJson<Plan>(File.ReadAllText(Path.Combine(Folder,"plan.json")));
            foreach(Icon icon in plan.icons)expected[icon.id]=icon;
            foreach(Entry entry in plan.inventory){
                ItemTemplate t=ItemTemplates.get((short)entry.id);
                if(t==null||t.iconID!=entry.icon||t.type!=entry.type||t.part!=entry.part)report.imageErrors.Add("Native inventory template differs from DB: "+entry.id);
                report.inventoryTemplatesChecked++;
            }
            Char real=Char.myCharz();equipped=new int[real.arrItemBody.Length];for(int n=0;n<equipped.Length;n++)equipped[n]=real.arrItemBody[n]==null?-1:real.arrItemBody[n].template.id;
            oldHead=real.head;oldBody=real.body;oldLeg=real.leg;oldBag=real.bag;
            foreach(Entry entry in plan.items)report.items.Add(new Result{id=entry.id,ready=entry.ready});
            Main.exhaustiveCatalogPaint=Paint;
            initialized=true;BeginPage();return;
        }
        if(drawing){Status("rendering all native poses and both directions");if(cycle>=96){drawing=false;page++;BeginPage();}return;}
        if(page*PageSize>=plan.items.Length){
            if(LoadIcons())Finish(true);return;
        }
        Status(Controller.isStopReadMessage?"waiting for native map transition":"downloading and validating page assets");
        if(Controller.isStopReadMessage){started=EditorApplication.timeSinceStartup;return;}
        if(!LoadIcons())return;
        bool all=true;
        for(int n=page*PageSize;n<System.Math.Min((page+1)*PageSize,plan.items.Length);n++){
            Entry entry=plan.items[n];if(!entry.ready)continue;
            if(entry.frames.Length>0){
                ClanImage flag=(ClanImage)ClanImage.idImages.get(entry.bag+string.Empty);
                if(flag==null||flag.idImage==null){Service.gI().requestBagImage((sbyte)entry.bag);all=false;}
                else if(flag.idImage.Length!=entry.frames.Length)Error(n,"server flag frame count differs from DB");
                else for(int i=0;i<entry.frames.Length;i++)if(flag.idImage[i]!=entry.frames[i])Error(n,"server flag frame ID differs from DB");
            }
            if(entry.mountCounts.Length==2)for(int layer=0;layer<2;layer++){
                FrameImage image=mSystem.getFraImage("mount_"+entry.part+"_"+layer);
                if(image==null||image.imgFrame==null){all=false;continue;}
                MainImage raw=ImgByName.getImagePath("mount_"+entry.part+"_"+layer,ImgByName.hashImagePath);
                bool blankLayer=raw.img!=null&&raw.img.w==1&&raw.img.h==1&&raw.img.texture.GetPixel(0,0).a==0;
                if(raw.nFrame!=entry.mountCounts[layer]||(!blankLayer&&image.nFrame!=entry.mountCounts[layer]))Error(n,"server mount frame count differs from DB");
            }
            if(entry.effect>=0){
                EffectData data=Effect.getEffDataById(entry.effect);
                if(data==null){new Effect(entry.effect,0,0,1,-1,1);all=false;}
                else if(data.img==null||data.frame==null){all=false;}
            }
        }
        if(!all&&EditorApplication.timeSinceStartup-started<90)return;
        if(!all)for(int n=page*PageSize;n<System.Math.Min((page+1)*PageSize,plan.items.Length);n++)if(plan.items[n].ready)Error(n,"asset response timeout");
        foreach(int id in pending)if(id>=0&&id<SmallImage.imgNew.Length&&validated.Contains(id)&&expected.ContainsKey(id)&&!string.IsNullOrEmpty(expected[id].sha256))SmallImage.createImage(id);
        drawing=true;cycle=0;captured=false;
    }
    private static void BeginPage(){
        actors.Clear();pending.Clear();started=EditorApplication.timeSinceStartup;requested.Clear();
        if(page*PageSize>=plan.items.Length){foreach(Icon icon in plan.icons)if(!validated.Contains(icon.id))pending.Add(icon.id);return;}
        var unique=new HashSet<int>();
        Action<int> add=id=>{if(id>=0&&unique.Add(id))pending.Add(id);};
        for(int n=page*PageSize;n<System.Math.Min((page+1)*PageSize,plan.items.Length);n++){
            Entry entry=plan.items[n];add(entry.icon);if(!entry.ready)continue;
            Char actor=new Char();actor.head=0;actor.body=57;actor.leg=58;actor.bag=-1;actor.cName="catalog";
            actor.setPartTemp(entry.slots[0],entry.slots[1],entry.slots[2],entry.bag);
            actor.isMiniPet=entry.category=="mini_pets";actor.statusMe=1;actors[n]=actor;
            if(entry.effect>=0){
                Effect effect=new Effect(entry.effect,actor,entry.category=="backs"?2:1,-1,50,(sbyte)-1);
                effect.typeEff=entry.category=="backs"?5:4;actor.addEffChar(effect);
            }
            int[] ids={actor.head,actor.body,actor.leg};
            for(int s=0;s<ids.Length;s++){
                if(ids[s]<0||ids[s]>=GameScr.parts.Length||GameScr.parts[ids[s]]==null){Error(n,"invalid native part index");continue;}
                Part p=GameScr.parts[ids[s]];foreach(PartImage pi in p.pi)if(pi!=null&&pi.id>0)add(pi.id);
                if(s==0&&ids[s]+1<GameScr.parts.Length&&GameScr.parts[ids[s]+1]!=null&&GameScr.parts[ids[s]+1].type==0)foreach(PartImage pi in GameScr.parts[ids[s]+1].pi)if(pi!=null&&pi.id>0&&expected.ContainsKey(pi.id)&&!string.IsNullOrEmpty(expected[pi.id].sha256))add(pi.id);
            }
            foreach(int id in entry.frames)add(id);
            if(entry.category=="follow_pets")add(entry.follow[0]);
            ItemTemplate template=ItemTemplates.get((short)entry.id);
            if(template==null||template.iconID!=entry.icon||template.type!=entry.type||template.part!=entry.part)Error(n,"native item template differs from live DB");
        }
        File.WriteAllText(Path.Combine(Folder,"results.json"),JsonUtility.ToJson(report,true));
    }
    private static bool LoadIcons(){
        int budget=6;bool all=true;double now=EditorApplication.timeSinceStartup;
        foreach(int id in pending){
            if(validated.Contains(id))continue;
            Icon icon;if(!expected.TryGetValue(id,out icon)||string.IsNullOrEmpty(icon.sha256)){
                string error="Source icon missing: "+id;if(!report.imageErrors.Contains(error))report.imageErrors.Add(error);validated.Add(id);continue;
            }
            sbyte[] cached=Rms.loadRMS(mGraphics.zoomLevel+"Small"+id);
            if(cached!=null){
                byte[] bytes=new byte[cached.Length];Buffer.BlockCopy(cached,0,bytes,0,bytes.Length);
                string hash;using(var sha=SHA256.Create())hash=BitConverter.ToString(sha.ComputeHash(bytes)).Replace("-","").ToLowerInvariant();
                if(hash==icon.sha256){
                    validated.Add(id);
                    if(SmallImage.imgNew[id]==null||SmallImage.imgNew[id].img==null||SmallImage.imgNew[id].img.getWidth()<=1)SmallImage.createImage(id);
                    continue;
                }
            }
            all=false;
            double prior;if(budget>0&&(!requested.TryGetValue(id,out prior)||now-prior>15)){if(SmallImage.imgNew[id]==null)SmallImage.imgNew[id]=new Small(SmallImage.imgEmpty,id);Service.gI().requestIcon(id);requested[id]=now;budget--;}
            if(now-started>120){string error="Downloaded icon missing or wrong bytes: "+id;if(!report.imageErrors.Contains(error))report.imageErrors.Add(error);validated.Add(id);}
        }
        return all;
    }
    public static void Error(int n,string message){if(!report.items[n].errors.Contains(message))report.items[n].errors.Add(message);}
    public static void Paint(){
        if(done||!initialized)return;
        GUI.depth=-1000;GUI.matrix=Matrix4x4.identity;GUI.color=Color.white;GUI.backgroundColor=Color.white;
        GUI.color=new Color(0.08f,0.10f,0.12f,1f);GUI.DrawTexture(new Rect(0,0,Screen.width,Screen.height),Texture2D.whiteTexture);GUI.color=Color.white;
        var style=new GUIStyle(GUI.skin.label);style.fontSize=16;style.normal.textColor=Color.white;
        GUI.Label(new Rect(12,0,Screen.width,32),"Catalog "+(page+1)+" / "+((plan.items.Length+PageSize-1)/PageSize)+" — "+(drawing?"native pose "+cycle:"loading assets")+" — verified PNGs: "+validated.Count,style);
        if(page*PageSize>=plan.items.Length)return;
        int z=mGraphics.zoomLevel;
        for(int n=page*PageSize;n<System.Math.Min((page+1)*PageSize,plan.items.Length);n++){
            Entry entry=plan.items[n];int local=n%PageSize;float width=Screen.width/6f,height=(Screen.height-34)/4f;
            float cellX=local%6*width,cellY=34+local/6*height;
            GUI.color=Color.white;GUI.BeginGroup(new Rect(cellX,cellY,width,height));
            GUI.Box(new Rect(0,0,width-2,height-2),"");
            GUI.Label(new Rect(6,2,width-12,40),entry.id+" · "+entry.name,style);
            GUI.Label(new Rect(6,40,width-12,24),entry.category+(entry.ready?"":" · BLOCKED"),style);
            try{
                Small icon=entry.icon>=0&&entry.icon<SmallImage.imgNew.Length?SmallImage.imgNew[entry.icon]:null;
                if(icon!=null&&icon.img!=null&&icon.img.getWidth()>1)GUI.DrawTexture(new Rect(8,72,72,72),icon.img.texture,ScaleMode.ScaleToFit,true);
                if(entry.ready&&drawing){
                    GUI.matrix=Matrix4x4.TRS(new Vector3(cellX*0.40f,cellY*0.40f,0),Quaternion.identity,new Vector3(0.60f,0.60f,1));
                    var g=new mGraphics();Char actor=actors[n];int x=(int)(width*0.64f/0.60f/z),y=(int)((height-20)/0.60f/z);
                    actor.cx=x;actor.cy=y;actor.cdir=cycle<48?-1:1;actor.cf=cycle%Char.CharInfo.Length;actor.statusMe=cycle<48?1:2;if(actor.isMiniPet){int[] poses={0,1,2,3,4,5,6,7,8,12};actor.cf=poses[cycle%poses.Length];}
                    if(entry.category=="follow_pets"){
                        Small image=SmallImage.imgNew[entry.follow[0]];if(image==null||image.img==null)throw new Exception("pet sprite not loaded");
                        int frame=cycle%entry.follow[3];g.drawRegion(image.img,0,frame*entry.follow[2],entry.follow[1],entry.follow[2],actor.cdir<0?2:0,x,y,3);
                    }else if(entry.category=="mounts"){
                        int saved=GameScr.cmx;try{
                            GameScr.cmx=0;actor.me=true;actor.idMount=(short)(entry.part>=0?30000+entry.part:-1);actor.genderMount=(sbyte)(entry.gender==3?0:entry.gender);actor.isMountVip=entry.id>=349&&entry.id<=351;actor.isEventMount=entry.id==396;actor.isSpeacialMount=entry.id==532;int phase=(cycle%48)/16;
                            actor.isStartMount=phase==0;actor.isMount=phase==1;actor.isEndMount=phase==2;actor.ySd=y+150;
                            actor.updateMount();actor.xMount=x;actor.yMount=y;actor.transMount=actor.cdir<0?0:2;
                            actor.paintMount1(g);actor.paintCharBody(g,x,y,actor.cdir,0,false);actor.paintMount2(g);
                        }finally{GameScr.cmx=saved;}
                    }else{
                        actor.paintCharBody(g,x,y,actor.cdir,actor.cf,entry.category=="backs"||entry.frames.Length>0);
                        if(entry.effect>=0){
                            EffectData data=Effect.getEffDataById(entry.effect);if(data==null||data.img==null||data.frame==null)throw new Exception("effect not loaded");
                            Effect effect=actor.getEffById(entry.effect);if(effect==null)throw new Exception("native character effect missing");
                            effect.update();effect.paint(g);
                            if(effect.currFrame<0||effect.currFrame>=data.frame.Length)throw new Exception("invalid native animation frame");
                            if(!report.items[n].effectFrames.Contains(effect.currFrame))report.items[n].effectFrames.Add(effect.currFrame);
                            if(cycle==95&&entry.effect==220&&report.items[n].effectFrames.Count<7)Error(n,"Urôn idle/walk action frames did not advance");
                        }
                    }
                    if(cycle>=48&&FullBodyAnimation.UsesDwarfActions(entry.bag,entry.frames.Length)){
                        int tick=(int)typeof(Char).GetField("fBag",System.Reflection.BindingFlags.Instance|System.Reflection.BindingFlags.NonPublic).GetValue(actor);
                        int frame=FullBodyAnimation.BackFrame(entry.bag,8,2,tick,0);
                        if(!report.items[n].backRunFrames.Contains(frame))report.items[n].backRunFrames.Add(frame);
                        if(cycle==95&&report.items[n].backRunFrames.Count<3)Error(n,"walking bag frames did not advance");
                    }
                    report.items[n].drawCalls++;
                    if(!report.items[n].nativePoses.Contains(actor.cf))report.items[n].nativePoses.Add(actor.cf);
                    if(!report.items[n].nativeDirections.Contains(actor.cdir))report.items[n].nativeDirections.Add(actor.cdir);
                    if(cycle==95&&Event.current.type==EventType.Repaint){actor.resetPartTemp();if(actor.head!=0||actor.body!=57||actor.leg!=58||actor.bag!=-1)Error(n,"preview restore kept previous item");}
                }
            }catch(Exception e){Error(n,e.GetType().Name+": "+e.Message);}
            finally{GUI.matrix=Matrix4x4.identity;GUI.EndGroup();}
        }
        if(drawing&&Event.current.type==EventType.Repaint){
            if(cycle==0&&!captured){ScreenCapture.CaptureScreenshot(Path.Combine(Folder,"page-"+page.ToString("D3")+".png"));captured=true;}
            if(cycle==3||cycle==7||cycle==9||cycle==11||cycle==25||cycle==66||cycle==69||cycle==73||cycle==75||cycle==77||cycle==91)
                ScreenCapture.CaptureScreenshot(Path.Combine(Folder,"page-"+page.ToString("D3")+"-pose-"+(cycle%Char.CharInfo.Length).ToString("D2")+"-"+(cycle<48?"left":"right")+".png"));
            cycle++;
        }
    }
    private static void Finish(bool complete){
        report.completed=complete;report.checkedImages=validated.Count;
        if(equipped!=null){Char real=Char.myCharz();report.equipmentUnchanged=real.head==oldHead&&real.body==oldBody&&real.leg==oldLeg&&real.bag==oldBag;for(int n=0;n<equipped.Length;n++)if(equipped[n]!=(real.arrItemBody[n]==null?-1:real.arrItemBody[n].template.id))report.equipmentUnchanged=false;}
        Directory.CreateDirectory(Folder);File.WriteAllText(Path.Combine(Folder,"results.json"),JsonUtility.ToJson(report,true));
        done=true;drawing=false;Main.exhaustiveCatalogPaint=null;EditorApplication.update-=Tick;
    }
}

#endif
