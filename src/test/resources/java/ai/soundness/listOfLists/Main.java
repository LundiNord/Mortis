import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<List<Integer>> l=new ArrayList<>(); for(int i=0;i<3;i++) l.add(new ArrayList<>()); l.get(1).add(4);
        if(l.get(1).size()==1){
            System.out.println("MARK1");
        }
        if(l.get(0).isEmpty()){
            System.out.println("MARK2");
        }

    }
}
