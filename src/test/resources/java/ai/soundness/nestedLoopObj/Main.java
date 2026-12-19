public class Main {
    public static void main(String[] args) {
        B b=new B();
        for(int i=0;i<args.length;i++){
            for(int j=0;j<2;j++){
                b.inc();
                if(b.v==3){
                    System.out.println("MARK1");
                }
            }
            if(b.v==2){
                System.out.println("MARK2");
            }
        }
        if(b.v==4){
            System.out.println("MARK3");
        }
        if(b.v==0){
            System.out.println("MARK4");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
