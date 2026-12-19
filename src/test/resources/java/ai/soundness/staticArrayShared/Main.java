public class Main {
    static int[] a=new int[2];
    static void set(){
        a[1]=4;
    }
    public static void main(String[] args) {
        Z z=new Z();
        z.put();
        set();
        if(a[0]==3){
            System.out.println("MARK1");
        }
        if(a[1]==4){
            System.out.println("MARK2");
        }
    }
}
class Z{void put(){Main.a[0]=3;}}
