package rx;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/** Standalone experiment uses the same title preprocessing as the service. */
public class CorrelationStudy {
  record Pair(String partition,String anchor,String text,boolean related,double score){}
  public static void main(String[] args)throws Exception{
    List<Pair> data=new ArrayList<>();
    for(String service: List.of("VPN gateway","Payroll portal","Remote desktop","Project share","Meeting room","Finance database","Mail server","Customer directory","Build agent","Printer queue","Staff intranet","Backup console")){
      String split=data.size()<60?"tune":"holdout";
      String base=service+" connection failed";
      for(String variant:List.of("connection failed "+service,service+" connection failed today","My "+service+" connection failed",service+" connection failed repeatedly today",service+" failed",service+" cannot connect",service+" login denied",service+" connection slow",service+" connection failed audit export",service+" access request")){
        boolean label=data.size()%10<6;
        data.add(new Pair(split,base,variant,label,Rules.similarity(base,variant)));
      }
    }
    Path dir=Path.of("benchmarks/raw-results");
    Files.write(dir.resolve("titles.csv"),data.stream().map(p->String.join(",",p.partition,p.anchor,p.text,""+p.related,""+p.score)).toList());
    StringBuilder out=new StringBuilder("partition,threshold,tp,fp,fn,tn,precision,recall,f1,nanos\n");
    double best=0,selected=0;
    for(String part:List.of("tune","holdout")){
      for(double threshold:part.equals("tune")?new double[]{.65,.7,.75,.8,.85,.9}:new double[]{selected,.8}){
        int tp=0,fp=0,fn=0,tn=0;
        long t=System.nanoTime();
        for(Pair p:data)if(p.partition.equals(part)){
          boolean positive=Rules.similarity(p.anchor,p.text)>=threshold;
          if(positive){if(p.related)tp++;else fp++;}
          else if(p.related)fn++;else tn++;
        }
        long ns=System.nanoTime()-t;
        double precision=tp/(double)(tp+fp),recall=tp/(double)(tp+fn),f1=2.*tp/(2*tp+fp+fn);
        if(part.equals("tune")&&f1>best){best=f1;selected=threshold;}
        out.append(part+","+threshold+","+tp+","+fp+","+fn+","+tn+","+precision+","+recall+","+f1+","+ns+"\n");
      }
    }
    Files.writeString(dir.resolve("correlation.csv"),out.toString());
  }
}
