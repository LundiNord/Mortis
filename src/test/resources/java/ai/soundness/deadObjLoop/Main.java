public class Main {
    public static void main(String[] args) {
        B b=new B();
        int i=0;
        do{
            if(b.v==2){
                System.out.println("MARK1");
            }
            b.inc();
            i++;
        }while(i<args.length+1);
        if(b.v==1){
            System.out.println("MARK2");
        }
        if(b.v==2){
            System.out.println("MARK3");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
