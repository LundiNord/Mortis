public class Main {
    public static void main(String[] args) {
        Bl b=new Bl().a(2).b(3);
        if(b.x==2&&b.y==3){
            System.out.println("MARK1");
        }
    }
}
class Bl{int x,y; Bl a(int v){x=v; return this;} Bl b(int v){y=v; return this;}}
