public class Main {
    public static void main(String[] args) {
        int[] a={1,2};
        int[] b=a.clone();
        b[0]=5;
        if(a[0]==1){
            System.out.println("MARK1");
        }
        if(b[0]==5){
            System.out.println("MARK2");
        }
        int[] c=java.util.Arrays.copyOf(a,3);
        if(c.length==3){
            System.out.println("MARK3");
        }
        java.util.Arrays.fill(a,7);
        if(a[1]==7){
            System.out.println("MARK4");
        }
    }
}
