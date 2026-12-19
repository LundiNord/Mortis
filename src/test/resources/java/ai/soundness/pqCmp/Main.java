import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
PriorityQueue<int[]> q=new PriorityQueue<>((a,b)->a[0]-b[0]); q.add(new int[]{3,0}); q.add(new int[]{1,7});
        if(q.poll()[1]==7){
            System.out.println("MARK1");
        }
        if(q.size()==1){
            System.out.println("MARK2");
        }

    }
}
