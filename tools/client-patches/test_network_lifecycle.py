"""Compile the real session classes and exercise local TCP; never contacts a game server."""
import argparse
from pathlib import Path
import subprocess
import tempfile

HARNESS = r'''
using System;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Reflection;
using System.Threading;
using System.Threading.Tasks;
using System.Collections.Generic;
namespace UnityEngine {
    public static class Debug { public static void Log(object x){} public static void LogWarning(object x){} public static void LogException(Exception x){} }
    public class TextAsset { public byte[] bytes; }
    public static class Resources { public static object Load(string name,Type type){throw new NotSupportedException();} }
}
public static class mSystem { public static sbyte[] convertToSbyte(byte[] b){return ArrayCast.cast(b);} }
public static class Cout { public static void LogError(string x){} public static void println(string x){} }
public static class Res { public static void outz(string x){} }
public static class Main { public static string mainThreadName="test"; }
public static class Controller { public static bool isStopReadMessage; }
public static class GameMidlet { public static string IP2;public static int PORT2;public static bool isConnect2; }
public static class GameCanvas { public static void connect2(){} }
public static class ServerListScreen { public static int testConnect; }
class Handler : IMessageHandler {
    public int connections,failures,disconnects;public Action<Message> message;
    public void onConnectOK(bool x){Interlocked.Increment(ref connections);}
    public void onConnectionFail(bool x){Interlocked.Increment(ref failures);}
    public void onDisconnected(bool x){Interlocked.Increment(ref disconnects);}
    public void onMessage(Message m){if(message!=null)message(m);}
}
class FailedWrite : MemoryStream { public override void WriteByte(byte b){throw new IOException("injected socket failure");} public override void Write(byte[] b,int o,int n){throw new IOException("injected socket failure");} }
class DelayedRead : MemoryStream {
    public readonly ManualResetEventSlim entered=new ManualResetEventSlim(),release=new ManualResetEventSlim();
    public DelayedRead():base(new byte[]{90,0,4,0,0,3,9}){}
    public override int ReadByte(){entered.Set();if(!release.Wait(5000))throw new IOException("test gate timed out");return base.ReadByte();}
    public override int Read(byte[] b,int o,int n){entered.Set();if(!release.Wait(5000))throw new IOException("test gate timed out");return base.Read(b,o,n);}
}
class Check {
    static int assertions;
    static readonly byte[] Key={7,13,29};
    static void Require(bool ok,string text){assertions++;if(!ok)throw new Exception(text);}
    static FieldInfo Field(Type t,string name){return t.GetField(name,BindingFlags.Static|BindingFlags.NonPublic|BindingFlags.Public);}
    static void Until(Func<bool> check,string text){var end=DateTime.UtcNow.AddSeconds(5);while(!check()){if(DateTime.UtcNow>end)throw new Exception(text);Thread.Sleep(1);}}
    static Message Out(int cmd,int id){var m=new Message(cmd);m.writer().writeInt(id);return m;}
    static void Update(Type t){t.GetMethod("update").Invoke(null,null);}
    static byte ReadByte(Stream stream){int b=stream.ReadByte();if(b<0)throw new EndOfStreamException();return (byte)b;}
    static byte Decrypt(Stream stream,ref int cursor){byte value=(byte)(ReadByte(stream)^Key[cursor]);cursor=(cursor+1)%Key.Length;return value;}
    static void Frame(Stream stream,int cmd,int id,ref int cursor,bool partial){
        byte[] bytes={(byte)cmd,0,4,(byte)(id>>24),(byte)(id>>16),(byte)(id>>8),(byte)id};
        for(int i=0;i<bytes.Length;i++){bytes[i]^=Key[cursor];cursor=(cursor+1)%Key.Length;}
        if(partial){foreach(byte b in bytes){stream.WriteByte(b);stream.Flush();}}else stream.Write(bytes,0,bytes.Length);
    }
    static TcpClient Connect(ISession session,Type type,TcpListener listener,Handler handler){
        int before=handler.connections;
        session.connect("127.0.0.1",((IPEndPoint)listener.LocalEndpoint).Port);
        session.connect("127.0.0.1",((IPEndPoint)listener.LocalEndpoint).Port);
        var pending=listener.AcceptTcpClientAsync();Require(pending.Wait(5000),"Connect timed out");var peer=pending.Result;
        peer.ReceiveTimeout=5000;var stream=peer.GetStream();
        Require(ReadByte(stream)==229&&ReadByte(stream)==0&&ReadByte(stream)==0,"Invalid handshake frame");
        byte[] response={229,0,11,3,7,10,16,0,0,0,0,0,0,0};stream.Write(response,0,response.Length);
        Until(()=>handler.connections==before+1,"Connect callback missing");
        int tx=0;Frame(stream,90,123,ref tx,true);
        bool received=false;handler.message=m=>{if(m.command==90&&m.reader().readInt()==123)received=true;};
        Until(()=>{Update(type);return received;},"Fragmented encrypted reply failed");
        Require(!listener.Pending(),"Duplicate connect opened another socket");
        return peer;
    }
    static void Run(Type type,ISession session){
        int startCount=assertions;
        session.close();var handler=new Handler();session.setHandler(handler);type.GetField("isMainSession").SetValue(null,false);
        // Close must discard both directions, even while the handshake has not completed.
        var sender=Field(type,"sender").GetValue(null);var queue=(List<Message>)sender.GetType().GetField("sendingMessage").GetValue(sender);
        queue.Add(Out(34,1));type.GetMethod("onRecieveMsg").Invoke(null,new object[]{new Message((sbyte)90,new sbyte[]{1})});
        session.close();Require(queue.Count==0,"Outgoing actions survived close: "+type.Name);
        Require(((MyVector)type.GetField("recieveMsg").GetValue(null)).size()==0,"Incoming actions survived close");
        var listener=new TcpListener(IPAddress.Loopback,0);listener.Start();
        try {
            for(int round=0;round<8;round++){
                using(var peer=Connect(session,type,listener,handler)){
                    var stream=peer.GetStream();const int producers=4,perProducer=100;
                    var read=Task.Run(()=>{
                        int rx=0;var next=new int[producers];var pending=new bool[producers];
                        for(int i=0;i<producers*perProducer*2;i++){
                            int cmd=Decrypt(stream,ref rx);int n=(Decrypt(stream,ref rx)<<8)|Decrypt(stream,ref rx);
                            if(n!=4)throw new Exception("Corrupted frame length: "+n);
                            int id=0;for(int b=0;b<n;b++)id=(id<<8)|Decrypt(stream,ref rx);
                            int producer=id/1000,index=id%1000;
                            if(producer>=producers||index!=next[producer]||cmd!=(pending[producer]?54:34))throw new Exception("Lost/reordered select-skill/attack pair");
                            if(pending[producer])next[producer]++;pending[producer]=!pending[producer];
                        }
                        foreach(int n in next)if(n!=perProducer)throw new Exception("Missing messages");
                        return rx;
                    });
                    var writers=new Task[producers];
                    for(int p=0;p<producers;p++){int producer=p;writers[p]=Task.Run(()=>{for(int j=0;j<perProducer;j++){session.sendMessage(Out(34,producer*1000+j));session.sendMessage(Out(54,producer*1000+j));}});}
                    Require(Task.WaitAll(writers,5000),"Producers stalled");Require(read.Wait(10000),"Queued writes stalled");
                    // Quit flushes final queued data in FIFO order before closing the socket.
                    object gate=Field(type,"networkLock").GetValue(null);
                    lock(gate){session.sendMessage(Out(34,999));type.GetMethod("close",new Type[]{typeof(bool)}).Invoke(session,new object[]{true});}
                    int cursor=read.Result;
                    Require(Decrypt(stream,ref cursor)==34&&Decrypt(stream,ref cursor)==0&&Decrypt(stream,ref cursor)==4,"Quit dropped final queued data");
                    int finalId=0;for(int b=0;b<4;b++)finalId=(finalId<<8)|Decrypt(stream,ref cursor);
                    Require(finalId==999&&stream.ReadByte()==-1,"Quit did not finish its final frame before EOF");
                    Require(!session.isConnected(),"Close left the transport connected");
                }
            }
            // A terminal server notification must survive EOF until the main thread reads it.
            using(var peer=Connect(session,type,listener,handler)){
                int tx=1;bool finalReply=false;handler.message=m=>finalReply=m.command==90&&m.reader().readInt()==321;
                Frame(peer.GetStream(),90,321,ref tx,true);peer.Client.Shutdown(SocketShutdown.Send);
                Until(()=>!session.isConnected(),"EOF did not close the session");Update(type);
                Require(finalReply,"EOF discarded the final server reply");
            }
            // Dispatch removes the packet before a handler can throw/re-enter.
            int calls=0;handler.message=m=>{calls++;if(calls==1)throw new InvalidOperationException("handler error");};
            var incoming=type.GetMethod("onRecieveMsg");incoming.Invoke(null,new object[]{new Message((sbyte)90,new sbyte[0])});incoming.Invoke(null,new object[]{new Message((sbyte)91,new sbyte[0])});
            try{Update(type);}catch(TargetInvocationException e){if(!(e.InnerException is InvalidOperationException))throw;}
            Update(type);Require(calls==2,"A throwing handler replayed/dropped a packet");
            // Force an old blocked collector to return only after a new connection is alive.
            var current=Field(type,"connectionId");var collectorType=type.GetNestedType("MessageCollector",BindingFlags.NonPublic);
            using(var first=Connect(session,type,listener,handler)){
                var delayed=new DelayedRead();var collector=Activator.CreateInstance(collectorType,BindingFlags.Instance|BindingFlags.Public|BindingFlags.NonPublic,null,new object[]{new BinaryReader(delayed),(int)current.GetValue(null)},null);
                var old=new Thread(()=>collectorType.GetMethod("run").Invoke(collector,null));old.IsBackground=true;old.Start();Require(delayed.entered.Wait(5000),"Old collector did not block");
                session.close();
                using(var replacement=Connect(session,type,listener,handler)){
                    int callbacks=handler.failures+handler.disconnects;bool stale=false;handler.message=m=>stale=true;
                    delayed.release.Set();Require(old.Join(5000),"Old collector did not stop");Update(type);
                    Require(session.isConnected()&&!stale&&handler.failures+handler.disconnects==callbacks,"Old collector altered a new session");
                    // A write error invalidates this cipher/socket, instead of silently dropping skills.
                    object gate=Field(type,"networkLock").GetValue(null);
                    lock(gate){Field(type,"dos").SetValue(null,new BinaryWriter(new FailedWrite()));session.sendMessage(Out(34,1));}
                    Until(()=>!session.isConnected(),"A failed write left a silently broken session connected");
                }
            }
        } finally {session.close();listener.Stop();}
        Console.WriteLine(type.Name+": "+(assertions-startCount)+" assertions passed; 6,400 ordered encrypted frames checked.");
    }
    public static void Main(){Run(typeof(Session_ME),Session_ME.gI());Run(typeof(Session_ME2),Session_ME2.gI());}
}
'''

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--client',type=Path,default=Path(__file__).resolve().parents[3]/'NroHihi')
    parser.add_argument('--sessions',type=Path,help='Optional before-fix session sources')
    args=parser.parse_args()
    src=args.client/'Assets/Scripts'
    with tempfile.TemporaryDirectory(prefix='nro-network-') as folder:
        folder=Path(folder);harness=folder/'Check.cs';harness.write_text(HARNESS,encoding='utf-8')
        files=[harness]+[(args.sessions or src)/(n+'.cs') for n in ['Session_ME','Session_ME2']]
        files += [src/(n+'.cs') for n in ['ISession','IMessageHandler','Message','myWriter','myReader','MyVector','ArrayCast']]
        exe=folder/'Check.exe';rsp=folder/'compile.rsp'
        rsp.write_text('/nologo\n/nostdlib+\n/target:exe\n/out:"'+str(exe)+'"\n'+ '\n'.join('/reference:"'+str(Path('C:/Windows/Microsoft.NET/Framework64/v4.0.30319')/n)+ '"' for n in ['mscorlib.dll','System.dll','System.Core.dll'])+'\n'+'\n'.join('"'+str(p)+'"' for p in files),encoding='utf-8')
        sdk=Path('C:/Program Files/dotnet/sdk');compiler=sorted(sdk.glob('*/Roslyn/bincore/csc.dll'))[-1]
        subprocess.run(['dotnet',str(compiler),'@'+str(rsp)],check=True)
        subprocess.run([str(exe)],check=True,timeout=120)

if __name__=='__main__':main()
