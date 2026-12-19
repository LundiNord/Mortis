public class Main {
    public static void main(String[] args) {
        int[] a={1};
        int[] b={1};
        if(java.util.Arrays.equals(a,b)){
            System.out.println("MARK1");
        }
        if(a!=b){
            System.out.println("MARK2");
        }
        if(!a.equals(b)){
            System.out.println("MARK3");
        }
    }
}
