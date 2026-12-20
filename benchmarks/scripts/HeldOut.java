package rx;
import java.nio.file.*;
import java.util.*;
public class HeldOut {
 public static void main(String[] args)throws Exception{
 List<String> results=new ArrayList<>();
 results.add("anchor,report,related,score,predicted,nanoseconds");
 for(String row:Files.readAllLines(Path.of("tests/fixtures/heldout.csv"))){
 var x=row.split(","); long t=System.nanoTime();
 double score=Rules.similarity(x[0],x[1]);
 long elapsed=System.nanoTime()-t;
 results.add(row+","+score+","+(score>=0.80)+","+elapsed);}
 Files.write(Path.of("benchmarks/raw-results/heldout.csv"),results);
 }
}
