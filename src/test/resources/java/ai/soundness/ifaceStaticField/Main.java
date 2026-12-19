public class Main {
    static C c=new C();
    public static void main(String[] args) {
        c.v=3;
        if(c.v==3){
            System.out.println("MARK1");
        }
        reset();
        if(c.v==0){
            System.out.println("MARK2");
        }
    }
    static void reset(){
        c=new C();
    }
}
class C{int v;}
