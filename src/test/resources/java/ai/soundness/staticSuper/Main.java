public class Main {
    public static void main(String[] args) {
        G.n=4;
        if(H.n==4){
            System.out.println("MARK1");
        }
        new G().add();
        if(G.n==5){
            System.out.println("MARK2");
        }
    }
}
class H{static int n;}
class G extends H{void add(){n++;}}
