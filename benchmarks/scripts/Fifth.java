package rx;
import java.nio.file.*;
import java.util.*;
public class Fifth {
 public static void main(String[] args)throws Exception{
  List<String> data=new ArrayList<>();
  data.add("split,anchor,candidate,related,baseline,current,nanos");
  for(String file:List.of("heldout","fifth")){
   for(String row:Files.readAllLines(Path.of("tests/fixtures/"+file+".csv"))){
    if(row.startsWith("split,"))continue;
    String line=file.equals("heldout")?"legacy,"+row:row;
    var pair=line.split(",");
    double old=Rules.baseline(pair[1],pair[2]);
    long start=System.nanoTime();
    double score=Rules.similarity(pair[1],pair[2]);
    long ns=System.nanoTime()-start;
    data.add(line+","+old+","+score+","+ns);
   }
  }
  Files.write(Path.of("benchmarks/raw-results/evaluation5.csv"),data);
 }
}
