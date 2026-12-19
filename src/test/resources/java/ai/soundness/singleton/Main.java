import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
G.get().n++; G.get().n++;
        if(G.get().n==2){
            System.out.println("MARK1");
        }
        if(G.made==1){
            System.out.println("MARK2");
        }

    }
}
class G{ private static G i; static int made; int n; static G get(){ if(i==null){ i=new G(); made++; } return i; } }