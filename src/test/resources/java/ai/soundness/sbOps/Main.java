import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
StringBuilder b=new StringBuilder("ab"); b.append(1).append('c').reverse(); b.setLength(2); String s=b.toString();
        if(s.equals("c1")){
            System.out.println("MARK1");
        }
        if(b.length()==2){
            System.out.println("MARK2");
        }

    }
}
