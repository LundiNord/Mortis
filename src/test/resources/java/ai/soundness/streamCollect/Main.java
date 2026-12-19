import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<String> l=List.of("b","a").stream().sorted().collect(java.util.stream.Collectors.toList());
        if(l.get(0).equals("a")){
            System.out.println("MARK1");
        }
        if(l.size()==2){
            System.out.println("MARK2");
        }

    }
}
