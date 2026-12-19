public class Main {
    static int flag;
    public static void main(String[] args) {
        C c=new C();
        c.set();
        if(flag==1){
            System.out.println("MARK1");
        }
    }
}
class C{void set(){Main.flag=1;}}
