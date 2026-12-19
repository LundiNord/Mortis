import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; Map<String,Integer> q=new HashMap<>(); try { int x=q.get("a"); s=1; } catch(NullPointerException e){ s=2; }
        if(s==2){
            System.out.println("MARK1");
        }

    }
}
