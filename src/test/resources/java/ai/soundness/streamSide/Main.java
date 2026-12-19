import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<Integer> o=new ArrayList<>(); List.of(1,2).stream().forEach(o::add);
        if(o.size()==2){
            System.out.println("MARK1");
        }

    }
}
