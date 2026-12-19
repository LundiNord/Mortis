public class Main {
    public static void main(String[] args) {
        K k=new K();
        if(k.v==5){
            System.out.println("MARK1");
        }
    }
}
class K{int v; K(){this(5);} K(int v){this.v=v;}}
