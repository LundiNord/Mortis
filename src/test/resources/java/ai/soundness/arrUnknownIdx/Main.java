public class Main {
    public static void main(String[] args) {
        int[] a=new int[4];
        a[args.length]=3;
        if(a[0]==3){
            System.out.println("MARK1");
        }
        if(a[2]==3){
            System.out.println("MARK2");
        }
        if(a[0]==0){
            System.out.println("MARK3");
        }
    }
}
