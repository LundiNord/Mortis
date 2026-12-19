public class Main {
    static int n;
    static int tick(){
        n++;
        return n;
    }
    public static void main(String[] args) {
        K k=new K();
        if(n==1){
            System.out.println("MARK1");
        }
        if(k.f==1&&k.v==5){
            System.out.println("MARK2");
        }
    }
}
class K{int f=Main.tick(); int v; K(){this(5);} K(int v){this.v=v;}}
