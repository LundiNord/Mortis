public class Main {
    static void set(int[] a){
        a[0]=9;
    }
    public static void main(String[] args) {
        int[] a=new int[2];
        set(a);
        if(a[0]==9){
            System.out.println("MARK1");
        }
    }
}
