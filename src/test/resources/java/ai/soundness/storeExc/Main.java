import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; try { Object[] o=new String[1]; o[0]=Integer.valueOf(1); s=1; } catch(ArrayStoreException e){ s=2; }
        if(s==2){
            System.out.println("MARK1");
        }

    }
}
