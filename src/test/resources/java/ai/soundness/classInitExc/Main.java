import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; try { s=K.v; } catch(ExceptionInInitializerError e){ s=2; } try { s+=K.v; } catch(NoClassDefFoundError e){ s+=5; }
        if(s==7){
            System.out.println("MARK1");
        }

    }
}
class K{ static int v=1/Integer.parseInt("0"); }