public class Main {
    static int n;
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        l.add(1);
        l.forEach(v->{n+=v;});
        if(n==1){
            System.out.println("MARK1");
        }
    }
}
