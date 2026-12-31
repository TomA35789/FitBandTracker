package com.fitbandtracker.app.data.remote

import com.fitbandtracker.app.data.remote.dto.OffBarcodeResponse
import com.fitbandtracker.app.data.remote.dto.OffSearchResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = "code,product_name,product_name_fr,brands,nutriments"
    ): OffBarcodeResponse

    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") query: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 24,
        @Query("lc") lang: String = "fr",
        @Query("fields") fields: String = "code,product_name,product_name_fr,brands,nutriments"
    ): OffSearchResponse
}
