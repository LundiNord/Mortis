public class Main {
    public static void main(String[] args) {
        B b=new B();
        for(int i=0;i<args.length;i++){
            b.inc();
        }
        if(b.v==0){
            System.out.println("MARK1");
        }
        if(b.v==2){
            System.out.println("MARK2");
        }
    }
}
class B{int v; void inc(){v++;}}
